package team.syndicate.terraform.engine.git.gitlab;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.models.Branch;
import org.gitlab4j.api.models.Project;
import org.gitlab4j.api.models.ProjectHook;
import org.gitlab4j.api.models.TreeItem;
import org.gitlab4j.api.webhook.PushEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.git.manager.AbstractGitManager;
import team.syndicate.terraform.engine.git.manager.IGitManager;
import team.syndicate.terraform.engine.git.manager.exception.GitAuthException;
import team.syndicate.terraform.engine.git.manager.exception.GitException;
import team.syndicate.terraform.engine.git.manager.exception.GitResourceNotFoundException;
import team.syndicate.terraform.engine.git.manager.util.GitUtils;
import team.syndicate.terraform.engine.git.manager.util.ParsedGitUrl;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;
import team.syndicate.terraform.engine.utils.Asserts;
import team.syndicate.terraform.engine.utils.CollectionUtils;
import team.syndicate.terraform.engine.utils.StringUtils;
import team.syndicate.terraform.engine.vault.IGitSecretManager;
import team.syndicate.terraform.engine.vault.IGitWebhookSecretManager;

import java.net.HttpURLConnection;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;

@Service
public class GitLabManager extends AbstractGitManager implements IGitManager {

    private static final Logger LOG = LoggerFactory.getLogger(GitLabManager.class);

    private static final String INVALID_URL_ERROR_MESSAGE = "Invalid GitLab URL. %s";
    private static final String GITLAB_TOKEN_HEADER = "x-gitlab-token";
    private static final String GITLAB_EVENT_HEADER = "x-gitlab-event";

    @Autowired
    public GitLabManager(IGitSecretManager secretManager,
                         IGitWebhookSecretManager webhookSecretManager) {
        super(secretManager, webhookSecretManager);
    }

    @Override
    protected Logger getLogger() {
        return LOG;
    }

    @Override
    public void validateStorageInfo(final String url, final String token, final String branch, final String subDirectory) {
        Asserts.notBlank(url, "git URL");
        Asserts.notBlank(token, "git token");
        Asserts.notBlank(branch, "git branch");

        ParsedGitUrl parsedGitUrl = GitUtils.parseUrl(url, getStorageType().name());
        try (GitLabApi api = new GitLabApi(parsedGitUrl.getDomainUrl(), token)) {
            Project project = api.getProjectApi().getProject(parsedGitUrl.getGroupName(), parsedGitUrl.getRepositoryName());
            Branch gitBranch = api.getRepositoryApi().getBranch(project, branch);
            if (StringUtils.isNotBlank(subDirectory)) {
                List<TreeItem> tree = api.getRepositoryApi().getTree(project, subDirectory, gitBranch.getName());
                if (CollectionUtils.isEmpty(tree)) {
                    throw new GitException(String.format("Directory %s is empty", subDirectory));
                }
            }
        } catch (Exception e) {
            throw handleException(e);
        }
    }

    @Override
    public long setupWebhook(final String templateUuid, final String callbackUrl,
                             final String token, final String repositoryUrl, final String branch) {
        final ParsedGitUrl parsedGitUrl = GitUtils.parseUrl(repositoryUrl, getStorageType().name());
        boolean webhookSecretCreated = false;
        try (GitLabApi api = new GitLabApi(parsedGitUrl.getDomainUrl(), token)) {
            final Project project = api.getProjectApi().getProject(parsedGitUrl.getGroupName(), parsedGitUrl.getRepositoryName());
            final String webhookToken = webhookSecretManager.generateAndSaveToken(templateUuid);
            webhookSecretCreated = true;
            final ProjectHook enabledHooks = new ProjectHook().withPushEvents(true).withPushEventsBranchFilter(branch);
            final ProjectHook createdHook = api.getProjectApi().addHook(project, callbackUrl, enabledHooks,
                    false, webhookToken);
            return createdHook.getId();
        } catch (Exception e) {
            throw handleException(e, templateUuid, webhookSecretCreated);
        }
    }

    @Override
    public void verifyWebhookCallbackIssuer(final String templateUuid, final String payload,
                                            final Map<String, String> headers) {
        final String tokenHeader = extractHeader(headers, GITLAB_TOKEN_HEADER);
        boolean valid = webhookSecretManager.verify(templateUuid, tokenHeader);
        if (!valid) {
            throw new IllegalStateException("Webhook callback issuer verification failed");
        }
    }

    @Override
    public boolean validateEvent(final String templateUuid, final Map<String, String> headers) {
        final String eventHeader = extractHeader(headers, GITLAB_EVENT_HEADER);
        if (PushEvent.X_GITLAB_EVENT.equalsIgnoreCase(eventHeader)) {
            return true;
        }
        throw new IllegalArgumentException(String.format("Got unknown event %s in webhook callback for template %s",
                eventHeader, templateUuid));
    }

    @Override
    public void updateWebhook(final String templateUuid, final String repositoryUrl,
                              final String webhookId, final String newBranch) {
        final ParsedGitUrl parsedGitUrl = GitUtils.parseUrl(repositoryUrl, getStorageType().name());
        final String token = secretManager.getSecret(templateUuid)
                .map(String::new)
                .orElseThrow();
        try (GitLabApi api = new GitLabApi(parsedGitUrl.getDomainUrl(), token)) {
            ProjectHook hook = api.getProjectApi().getHook(parsedGitUrl.getFullRepositoryName(), Long.valueOf(webhookId));
            hook.setPushEventsBranchFilter(newBranch);
            api.getProjectApi().modifyHook(hook);
        } catch (Exception e) {
            throw handleException(e);
        }
    }

    @Override
    public void deleteWebhook(final String templateUuid, final String repositoryUrl, final String webhookId) {
        final ParsedGitUrl parsedGitUrl = GitUtils.parseUrl(repositoryUrl, getStorageType().name());
        final String token = secretManager.getSecret(templateUuid)
                .map(String::new)
                .orElseThrow();
        try (GitLabApi api = new GitLabApi(parsedGitUrl.getDomainUrl(), token)) {
            api.getProjectApi().deleteHook(parsedGitUrl.getFullRepositoryName(), Long.valueOf(webhookId));
        } catch (Exception e) {
            throw handleException(e);
        } finally {
            webhookSecretManager.deleteSecret(templateUuid);
        }
    }

    @Override
    public TerraformTemplateStorageType getStorageType() {
        return TerraformTemplateStorageType.GITLAB;
    }

    private GitException handleException(final Exception e, final String templateId, final boolean deleteWebhookSecret) {
        if (deleteWebhookSecret) {
            webhookSecretManager.deleteSecret(templateId);
        }
        return handleException(e);
    }

    private GitException handleException(Exception e) {
        if (e instanceof GitLabApiException gitLabApiException) {
            return handleException(gitLabApiException);
        }
        if (e instanceof URISyntaxException) {
            return new GitException(String.format(INVALID_URL_ERROR_MESSAGE, e.getMessage()));
        }
        return new GitException(e.getMessage(), e);
    }

    private GitException handleException(final GitLabApiException e) {
        final int httpStatus = e.getHttpStatus();
        return switch (httpStatus) {
            case HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN ->
                    new GitAuthException(String.format("Invalid GitLab credentials: %s", e.getMessage()));
            case HttpURLConnection.HTTP_NOT_FOUND -> new GitResourceNotFoundException(e.getMessage());
            default -> new GitException(e.getMessage());
        };
    }
}
