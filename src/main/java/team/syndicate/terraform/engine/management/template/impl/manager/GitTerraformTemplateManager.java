package team.syndicate.terraform.engine.management.template.impl.manager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.git.manager.IGitManager;
import team.syndicate.terraform.engine.management.git.IGitManagerProvider;
import team.syndicate.terraform.engine.management.interfaces.service.IExecutionDirectoryProvider;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineStackInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateLockService;
import team.syndicate.terraform.engine.management.interfaces.webhook.IApiUrlProvider;
import team.syndicate.terraform.engine.management.model.CreateOrUpdateTerraformTemplateParams;
import team.syndicate.terraform.engine.management.model.internal.WebHookAction;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSender;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSenderContextResolver;
import team.syndicate.terraform.engine.management.template.internal.ITerraformTemplateInternalStorageCaller;
import team.syndicate.terraform.engine.management.util.TerraformInternalStoragePathUtils;
import team.syndicate.terraform.engine.management.webhook.SupportsTerraformWebhook;
import team.syndicate.terraform.engine.management.webhook.processor.ITerraformWebhookProcessorProvider;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;
import team.syndicate.terraform.engine.utils.FileUtils;
import team.syndicate.terraform.engine.utils.SecurityUtils;
import team.syndicate.terraform.engine.utils.StringUtils;
import team.syndicate.terraform.engine.vault.IGitSecretManager;
import team.syndicate.terraform.engine.vault.ITerraformVariableSecretManager;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
public class GitTerraformTemplateManager extends AbstractTerraformWebhookTemplateManager implements SupportsTerraformWebhook {

    private static final Logger LOG = LoggerFactory.getLogger(GitTerraformTemplateManager.class);

    private final IGitManagerProvider gitManagerProvider;
    private final IGitSecretManager gitSecretManager;
    private final IExecutionDirectoryProvider executionDirectoryProvider;

    @Autowired
    public GitTerraformTemplateManager(ITerraformEngineTemplateInfoService templateInfoManager,
                                       ITerraformEngineStackInfoService stackInfoManager,
                                       ITerraformTemplateInternalStorageCaller internalStorageCaller,
                                       Optional<IRabbitMqTerraformMessageSenderContextResolver> terraformMessageSenderResolver,
                                       IRabbitMqTerraformMessageSender terraformMessageSender,
                                       ITerraformVariableSecretManager variableSecretManager,
                                       Optional<ITerraformEngineTemplateLockService> lockService,
                                       ITerraformWebhookProcessorProvider webhookProcessorProvider,
                                       IApiUrlProvider apiUrlProvider,
                                       IGitManagerProvider gitManagerProvider,
                                       IGitSecretManager gitSecretManager,
                                       IExecutionDirectoryProvider executionDirectoryProvider) {
        super(templateInfoManager, stackInfoManager, internalStorageCaller, terraformMessageSenderResolver, terraformMessageSender, variableSecretManager,
                lockService, webhookProcessorProvider, apiUrlProvider);
        this.gitManagerProvider = gitManagerProvider;
        this.gitSecretManager = gitSecretManager;
        this.executionDirectoryProvider = executionDirectoryProvider;
    }

    private static Map<String, String> buildTemplateStorageParams(final CreateOrUpdateTerraformTemplateParams.GitStorageSpecificInfo gitStorageInfo) {
        final Map<String, String> storageParams = HashMap.newHashMap(5);
        storageParams.put(TerraformTemplateStorageInfo.Fields.GIT_URL, gitStorageInfo.getGitUrl());
        storageParams.put(TerraformTemplateStorageInfo.Fields.GIT_BRANCH, gitStorageInfo.getGitBranch());
        storageParams.put(TerraformTemplateStorageInfo.Fields.GIT_SUB_DIRECTORY, gitStorageInfo.getGitSubFolder());
        final String webhookAction = WebHookAction.fromValue(gitStorageInfo.getWebHookAction()).name();
        storageParams.put(TerraformTemplateStorageInfo.Fields.WEBHOOK_ACTION, webhookAction);
        return storageParams;
    }

    @Override
    protected boolean needToDeleteOldWebhook(final TerraformTemplateStorageInfo oldStorageInfo,
                                             final TerraformTemplateStorageInfo newStorageInfo) {
        final Map<String, String> oldStorageParams = oldStorageInfo.getStorageParams();
        final String webhookId = oldStorageParams.get(TerraformTemplateStorageInfo.Fields.WEBHOOK_ID);
        if (StringUtils.isBlank(webhookId)) {
            return false;
        }

        boolean providerChanged = !Objects.equals(oldStorageInfo.getStorageType(), newStorageInfo.getStorageType());
        if (providerChanged) {
            return true;
        }

        final Map<String, String> newStorageParams = newStorageInfo.getStorageParams();
        return !Objects.equals(oldStorageParams.get(TerraformTemplateStorageInfo.Fields.GIT_URL),
                newStorageParams.get(TerraformTemplateStorageInfo.Fields.GIT_URL));
    }

    @Override
    protected boolean needToUpdateExistingWebhook(final TerraformTemplateStorageInfo oldStorageInfo,
                                                  final TerraformTemplateStorageInfo newStorageInfo) {
        final Map<String, String> oldStorageParams = oldStorageInfo.getStorageParams();
        final String webhookId = oldStorageParams.get(TerraformTemplateStorageInfo.Fields.WEBHOOK_ID);
        if (StringUtils.isBlank(webhookId)) {
            return false;
        }

        final Map<String, String> newStorageParams = newStorageInfo.getStorageParams();
        return !Objects.equals(oldStorageParams.get(TerraformTemplateStorageInfo.Fields.GIT_BRANCH),
                newStorageParams.get(TerraformTemplateStorageInfo.Fields.GIT_BRANCH));
    }

    @Override
    protected void updateExistingWebhook(final ITerraformTemplateInfo existingTemplate,
                                         final TerraformTemplateStorageInfo newStorageInfo) {
        final TerraformTemplateStorageInfo storageInfo = existingTemplate.getStorageInfo();
        final IGitManager gitManager = gitManagerProvider.provideManager(storageInfo.getStorageType());
        final Map<String, String> storageParams = storageInfo.getStorageParams();
        getLogger().info("Updating existing webhook");
        gitManager.updateWebhook(existingTemplate.getTemplateId(),
                storageParams.get(TerraformTemplateStorageInfo.Fields.GIT_URL),
                storageParams.get(TerraformTemplateStorageInfo.Fields.WEBHOOK_ID),
                newStorageInfo.getStorageParams().get(TerraformTemplateStorageInfo.Fields.GIT_BRANCH));
    }

    @Override
    protected TerraformTemplateStorageInfo validateStorageInfo(final CreateOrUpdateTerraformTemplateParams params) {
        final CreateOrUpdateTerraformTemplateParams.GitStorageSpecificInfo gitStorageInfo = getStorageInfo(params);
        final TerraformTemplateStorageType storageType = validateStorageType(gitStorageInfo);
        final IGitManager gitManager = gitManagerProvider.provideManager(storageType);

        gitManager.validateStorageInfo(gitStorageInfo.getGitUrl(), gitStorageInfo.getGitToken(),
                gitStorageInfo.getGitBranch(), gitStorageInfo.getGitSubFolder());
        LOG.info("Storage info is valid");

        final Map<String, String> storageParams = buildTemplateStorageParams(gitStorageInfo);
        return new TerraformTemplateStorageInfo().withStorageType(storageType)
                .withStorageParams(storageParams);
    }

    @Override
    protected int saveStorageCredentials(final ITerraformTemplateInfo terraformTemplate,
                                         final CreateOrUpdateTerraformTemplateParams params) {
        final CreateOrUpdateTerraformTemplateParams.GitStorageSpecificInfo gitStorageInfo = getStorageInfo(params);
        final int secretVersion = gitSecretManager.createSecret(terraformTemplate.getTemplateId(), gitStorageInfo.getGitToken().toCharArray());
        LOG.info("Git token saved to Vault");
        return secretVersion;
    }

    @Override
    protected void deleteStorageCredentials(final ITerraformTemplateInfo terraformTemplateInfo,
                                            final Integer credentialsVersion) {
        if (credentialsVersion == null) {
            gitSecretManager.deleteSecret(terraformTemplateInfo.getTemplateId());
        } else {
            gitSecretManager.deleteSecretVersion(terraformTemplateInfo.getTemplateId(), credentialsVersion);
        }
        LOG.info("Git token was deleted from Vault");
    }

    @Override
    public Long setupWebhook(final ITerraformTemplateInfo terraformTemplate,
                             final CreateOrUpdateTerraformTemplateParams params) {
        final CreateOrUpdateTerraformTemplateParams.GitStorageSpecificInfo gitStorageInfo = getStorageInfo(params);
        final TerraformTemplateStorageType storageType = validateStorageType(gitStorageInfo);
        final IGitManager gitManager = gitManagerProvider.provideManager(storageType);

        final String callbackUrl = apiUrlProvider.generateWebhookCallbackUrl(terraformTemplate);
        return gitManager.setupWebhook(terraformTemplate.getTemplateId(), callbackUrl,
                gitStorageInfo.getGitToken(), gitStorageInfo.getGitUrl(), gitStorageInfo.getGitBranch());
    }

    @Override
    public void deleteWebhook(final ITerraformTemplateInfo template) {
        final TerraformTemplateStorageInfo storageInfo = template.getStorageInfo();
        deleteWebhook(template, storageInfo);
    }

    @Override
    public void deleteWebhook(final ITerraformTemplateInfo template,
                              final TerraformTemplateStorageInfo storageInfo) {
        final Map<String, String> storageParams = storageInfo.getStorageParams();
        final String repositoryUrl = storageParams.get(TerraformTemplateStorageInfo.Fields.GIT_URL);
        final String webhookId = storageParams.get(TerraformTemplateStorageInfo.Fields.WEBHOOK_ID);
        if (StringUtils.isBlank(webhookId)) {
            return;
        }

        final IGitManager gitManager = gitManagerProvider.provideManager(storageInfo.getStorageType());
        getLogger().info("Deleting webhook: {}", webhookId);
        gitManager.deleteWebhook(template.getTemplateId(), repositoryUrl, webhookId);
    }

    @Override
    protected void verifyUpdatePossible(final ITerraformTemplateInfo existingTemplate,
                                        final CreateOrUpdateTerraformTemplateParams params) {
        final TerraformTemplateStorageInfo storageInfo = existingTemplate.getStorageInfo();
        final TerraformTemplateStorageType templateStorageType = storageInfo.getStorageType();
        if (!templateStorageType.isGitBased()) {
            throw new IllegalStateException(
                    String.format(CHANGE_STORAGE_TYPE_ERROR_MESSAGE, existingTemplate.getName(), templateStorageType));
        }
    }

    @Override
    protected void clearStorageContent(final ITerraformTemplateInfo template) {
        super.clearStorageContent(template);
        gitSecretManager.deleteSecret(template.getTemplateId());
    }

    @Override
    protected File downloadTemplateFromStorage(TerraformPipeLineContext context, File targetDirectory) {
        ITerraformTemplateInfo template = context.getTemplate();
        TerraformTemplateStorageInfo storageInfo = template.getStorageInfo();
        TerraformTemplateStorageType storageType = storageInfo.getStorageType();
        Map<String, String> storageParams = storageInfo.getStorageParams();
        char[] token = gitSecretManager.getSecret(template.getTemplateId()).orElseThrow();
        String subDirectory = storageParams.get(TerraformTemplateStorageInfo.Fields.GIT_SUB_DIRECTORY);
        gitManagerProvider.provideManager(storageType)
                .clone(token, storageParams.get(TerraformTemplateStorageInfo.Fields.GIT_URL),
                        targetDirectory, storageParams.get(TerraformTemplateStorageInfo.Fields.GIT_BRANCH), subDirectory);
        SecurityUtils.clearSensitiveData(token);
        return getTemplateFile(targetDirectory, subDirectory);
    }

    private TerraformTemplateStorageType validateStorageType(final CreateOrUpdateTerraformTemplateParams.GitStorageSpecificInfo gitStorageInfo) {
        final TerraformTemplateStorageType storageType = gitStorageInfo.getStorageType();
        if (!storageType.isGitBased()) {
            throw new IllegalArgumentException(String.format("Specified provider %s is not a git-based provider", storageType));
        }
        return storageType;
    }

    private CreateOrUpdateTerraformTemplateParams.GitStorageSpecificInfo getStorageInfo(final CreateOrUpdateTerraformTemplateParams params) {
        CreateOrUpdateTerraformTemplateParams.StorageSpecificInfo storageSpecificInfo = params.getStorageInfo();
        if (storageSpecificInfo instanceof CreateOrUpdateTerraformTemplateParams.GitStorageSpecificInfo gitStorageSpecificInfo) {
            return gitStorageSpecificInfo;
        }
        throw new IllegalArgumentException("Got malformed terraform template params");
    }

    @Override
    protected Logger getLogger() {
        return LOG;
    }

    @Override
    protected void copyPaasBaseTemplateToInternalStorage(final ITerraformTemplateInfo terraformTemplate, final String serviceName) {
        final Optional<String> workingDirectory = executionDirectoryProvider.getBaseExecutionDirectory();
        if (workingDirectory.isEmpty()) {
            throw new IllegalStateException("Base execution directory is not set");
        }

        final Path targetDirectoryPath = Paths.get(workingDirectory.get(), "paas", String.valueOf(System.currentTimeMillis()));
        final File targetDirectory = targetDirectoryPath.toFile();
        try {
            final File templateDirectory = cloneTemplateRepository(terraformTemplate.getTemplateId(),
                    terraformTemplate.getStorageInfo(), targetDirectory);
            final String templateDirectoryPath = TerraformInternalStoragePathUtils.getPaasTemplateDirectoryPath(terraformTemplate, serviceName);
            internalStorageCaller.uploadDirectory(templateDirectoryPath, templateDirectory);
        } finally {
            FileUtils.clearDirectory(Path.of(targetDirectory.getAbsolutePath()));
        }
    }

    private File cloneTemplateRepository(final String templateId, final TerraformTemplateStorageInfo storageInfo,
                                         final File targetDirectory) {
        TerraformTemplateStorageType storageType = storageInfo.getStorageType();
        Map<String, String> storageParams = storageInfo.getStorageParams();
        char[] token = gitSecretManager.getSecret(templateId).orElseThrow();
        String subDirectory = storageParams.get(TerraformTemplateStorageInfo.Fields.GIT_SUB_DIRECTORY);
        gitManagerProvider.provideManager(storageType)
                .clone(token, storageParams.get(TerraformTemplateStorageInfo.Fields.GIT_URL),
                        targetDirectory, storageParams.get(TerraformTemplateStorageInfo.Fields.GIT_BRANCH), subDirectory);
        SecurityUtils.clearSensitiveData(token);
        return getTemplateFile(targetDirectory, subDirectory);
    }

    @Override
    public Collection<TerraformTemplateStorageType> getSupportedStorageTypes() {
        return Set.of(TerraformTemplateStorageType.GITHUB, TerraformTemplateStorageType.GITLAB);
    }

    @Override
    protected void verifyWebhookCallbackIssuer(final ITerraformTemplateInfo template,
                                               final String payload,
                                               final Map<String, String> headers) {
        final IGitManager gitManager = getGitManager(template);
        gitManager.verifyWebhookCallbackIssuer(template.getTemplateId(), payload, headers);
    }

    @Override
    protected boolean validateEvent(final ITerraformTemplateInfo template,
                                    final Map<String, String> headers) {
        final IGitManager gitManager = getGitManager(template);
        return gitManager.validateEvent(template.getTemplateId(), headers);
    }

    private IGitManager getGitManager(final ITerraformTemplateInfo template) {
        final TerraformTemplateStorageType storageType = template.getStorageInfo().getStorageType();
        return gitManagerProvider.provideManager(storageType);
    }
}
