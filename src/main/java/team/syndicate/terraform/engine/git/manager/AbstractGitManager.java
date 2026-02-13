package team.syndicate.terraform.engine.git.manager;

import org.eclipse.jgit.api.CheckoutCommand;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.slf4j.Logger;
import team.syndicate.terraform.engine.git.manager.exception.GitException;
import team.syndicate.terraform.engine.utils.FileUtils;
import team.syndicate.terraform.engine.vault.IGitSecretManager;
import team.syndicate.terraform.engine.vault.IGitWebhookSecretManager;
import team.syndicate.terraform.engine.utils.Asserts;
import team.syndicate.terraform.engine.utils.StringUtils;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Map;

public abstract class AbstractGitManager implements IGitManager {

    protected final IGitSecretManager secretManager;
    protected final IGitWebhookSecretManager webhookSecretManager;

    protected AbstractGitManager(IGitSecretManager secretManager,
                                 IGitWebhookSecretManager webhookSecretManager) {
        this.secretManager = secretManager;
        this.webhookSecretManager = webhookSecretManager;
    }

    @Override
    public void clone(char[] token, String gitUrl, File destinationDirectory, String branch, String repoSubDirectory) {
        Asserts.notNull(token, "token");
        Asserts.notBlank(gitUrl, "gitUrl");
        Asserts.notNull(destinationDirectory, "destinationDirectory");
        Asserts.notBlank(branch, "branch");

        CredentialsProvider credentialsProvider = new UsernamePasswordCredentialsProvider("PRIVATE-TOKEN", token);
        CloneCommand cloneCommand = Git.cloneRepository()
                .setCredentialsProvider(credentialsProvider)
                .setURI(gitUrl)
                .setDirectory(destinationDirectory)
                .setNoCheckout(true)
                .setDepth(1)
                .setBranchesToClone(Collections.singleton("refs/heads/" + branch))
                .setBranch(branch);
        try (Git git = cloneCommand.call()) {
            String fullBranchName = "origin/" + branch;
            CheckoutCommand checkoutCommand = git.checkout()
                    .setName(fullBranchName)
                    .setStartPoint(fullBranchName);
            if (StringUtils.isNotBlank(repoSubDirectory)) {
                checkoutCommand.addPath(repoSubDirectory);
            } else {
                checkoutCommand.setAllPaths(true);
            }
            checkoutCommand.call();
        } catch (GitAPIException e) {
            String errorMessage = String.format(
                    "Failed to clone repository to %s directory. Repository url: %s, branch: %s, subPath: %s. Reason: %s",
                    destinationDirectory.getName(), gitUrl, branch, repoSubDirectory, e.getMessage());
            getLogger().error(errorMessage);
            throw new GitException(errorMessage, e);
        } finally {
            clearGitFolder(destinationDirectory);
        }
    }

    private void clearGitFolder(File destinationDirectory) {
        Path pathToClear = Paths.get(destinationDirectory.getAbsolutePath(), ".git");
        FileUtils.clearDirectory(pathToClear);
    }

    protected String extractHeader(final Map<String, String> headers, final String headerName) {
        return headers.keySet().stream()
                .filter(headerName::equalsIgnoreCase)
                .map(headers::get)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(String.format("%s header is missing", headerName)));
    }

    protected abstract Logger getLogger();
}
