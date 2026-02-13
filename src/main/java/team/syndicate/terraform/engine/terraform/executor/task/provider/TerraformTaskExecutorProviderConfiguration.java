package team.syndicate.terraform.engine.terraform.executor.task.provider;

import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformFileManager;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformPipeLineResultObserver;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformSensitiveVariableManager;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformStackInfoManager;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformTemplateDownloader;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformTemplateInfoManager;
import team.syndicate.terraform.engine.terraform.variable.context.IContextVariableResolver;
import team.syndicate.terraform.engine.terraform.variable.prefix.ITerraformVariablePrefixHandler;

import java.util.Collection;
import java.util.Map;

public class TerraformTaskExecutorProviderConfiguration {

    private final ITerraformTemplateInfoManager templateInfoManager;
    private final ITerraformStackInfoManager stackInfoManager;
    private final ITerraformFileManager fileManager;
    private final ITerraformTemplateDownloader templateProvider;
    private final ITerraformSensitiveVariableManager sensitiveVariableManager;
    private final ITerraformPipeLineResultObserver pipeLineResultObserver;
    private final Map<String, IContextVariableResolver> contextVariableResolvers;
    private final Collection<ITerraformVariablePrefixHandler> variablePrefixHandlers;
    private final String workingDirectory;

    private TerraformTaskExecutorProviderConfiguration(Builder builder) {
        this.templateInfoManager = builder.templateInfoManager;
        this.stackInfoManager = builder.stackInfoManager;
        this.fileManager = builder.fileManager;
        this.templateProvider = builder.templateProvider;
        this.sensitiveVariableManager = builder.sensitiveVariableManager;
        this.pipeLineResultObserver = builder.pipeLineResultObserver;
        this.contextVariableResolvers = builder.contextVariableResolvers;
        this.variablePrefixHandlers = builder.variablePrefixHandlers;
        this.workingDirectory = builder.workingDirectory;
    }

    public static Builder builder() {
        return new Builder();
    }

    public ITerraformTemplateInfoManager getTemplateInfoManager() {
        return templateInfoManager;
    }

    public ITerraformStackInfoManager getStackInfoManager() {
        return stackInfoManager;
    }

    public ITerraformFileManager getFileManager() {
        return fileManager;
    }

    public ITerraformTemplateDownloader getTemplateProvider() {
        return templateProvider;
    }

    public ITerraformSensitiveVariableManager getSensitiveVariableManager() {
        return sensitiveVariableManager;
    }

    public ITerraformPipeLineResultObserver getPipeLineResultObserver() {
        return pipeLineResultObserver;
    }

    public Map<String, IContextVariableResolver> getContextVariableResolvers() {
        return contextVariableResolvers;
    }

    public Collection<ITerraformVariablePrefixHandler> getVariablePrefixHandlers() {
        return variablePrefixHandlers;
    }

    public String getWorkingDirectory() {
        return workingDirectory;
    }

    public static class Builder {
        private ITerraformTemplateInfoManager templateInfoManager;
        private ITerraformStackInfoManager stackInfoManager;
        private ITerraformFileManager fileManager;
        private ITerraformTemplateDownloader templateProvider;
        private ITerraformSensitiveVariableManager sensitiveVariableManager;
        private ITerraformPipeLineResultObserver pipeLineResultObserver;
        private Map<String, IContextVariableResolver> contextVariableResolvers;
        private Collection<ITerraformVariablePrefixHandler> variablePrefixHandlers;
        private String workingDirectory;

        private Builder() {
        }

        public Builder withTemplateInfoManager(ITerraformTemplateInfoManager templateInfoManager) {
            this.templateInfoManager = templateInfoManager;
            return this;
        }

        public Builder withStackInfoManager(ITerraformStackInfoManager stackInfoManager) {
            this.stackInfoManager = stackInfoManager;
            return this;
        }

        public Builder withFileManager(ITerraformFileManager fileManager) {
            this.fileManager = fileManager;
            return this;
        }

        public Builder withTemplateProvider(ITerraformTemplateDownloader templateProvider) {
            this.templateProvider = templateProvider;
            return this;
        }

        public Builder withSensitiveVariableManager(ITerraformSensitiveVariableManager sensitiveVariableManager) {
            this.sensitiveVariableManager = sensitiveVariableManager;
            return this;
        }

        public Builder withPipeLineResultObserver(ITerraformPipeLineResultObserver pipeLineResultObserver) {
            this.pipeLineResultObserver = pipeLineResultObserver;
            return this;
        }

        public Builder withContextVariableResolvers(Map<String, IContextVariableResolver> contextVariableResolvers) {
            this.contextVariableResolvers = contextVariableResolvers;
            return this;
        }

        public Builder withVariablePrefixHandlers(Collection<ITerraformVariablePrefixHandler> variablePrefixHandlers) {
            this.variablePrefixHandlers = variablePrefixHandlers;
            return this;
        }

        public Builder withWorkingDirectory(String workingDirectory) {
            this.workingDirectory = workingDirectory;
            return this;
        }

        public TerraformTaskExecutorProviderConfiguration build() {
            return new TerraformTaskExecutorProviderConfiguration(this);
        }
    }
}
