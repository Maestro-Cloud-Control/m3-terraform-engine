package team.syndicate.terraform.engine.terraform.integration.model;

import java.util.Map;
import java.util.Set;

public class TerraformTemplateUpdateContext {

    private UpdateParameter<TemplateStatus> newStatus;
    private UpdateParameter<Set<String>> newProviders;
    private UpdateParameter<Map<String, TerraformTemplateVariable>> newTemplateVariables;
    private UpdateParameter<Map<String, TerraformUserVariable>> newUserVariables;
    private boolean updateLasModificationTimestamp;
    private UpdateParameter<String> newStackId;
    private UpdateParameter<Long> newStackCreationTimestamp;
    private UpdateParameter<Long> newStackModificationTimestamp;
    private UpdateParameter<String> newErrorMessage;
    private UpdateParameter<Map<String, Object>> newMetadata; // todo move to TerraformEngineTemplateUpdateContext

    public UpdateParameter<TemplateStatus> getNewStatus() {
        return newStatus;
    }

    public TerraformTemplateUpdateContext withNewStatus(final TemplateStatus newStatus) {
        this.newStatus = new UpdateParameter<>(newStatus);
        return this;
    }

    public UpdateParameter<Set<String>> getNewProviders() {
        return newProviders;
    }

    public TerraformTemplateUpdateContext withNewProviders(Set<String> newProviders) {
        this.newProviders = new UpdateParameter<>(newProviders);
        return this;
    }

    public UpdateParameter<Map<String, TerraformTemplateVariable>> getNewTemplateVariables() {
        return newTemplateVariables;
    }

    public TerraformTemplateUpdateContext withNewTemplateVariables(Map<String, TerraformTemplateVariable> newTemplateVariables) {
        this.newTemplateVariables = new UpdateParameter<>(newTemplateVariables);
        return this;
    }

    public UpdateParameter<Map<String, TerraformUserVariable>> getNewUserVariables() {
        return newUserVariables;
    }

    public TerraformTemplateUpdateContext withNewUserVariables(Map<String, TerraformUserVariable> newUserVariables) {
        this.newUserVariables = new UpdateParameter<>(newUserVariables);
        return this;
    }

    public boolean isUpdateLasModificationTimestamp() {
        return updateLasModificationTimestamp;
    }

    public TerraformTemplateUpdateContext withUpdateLasModificationTimestamp() {
        this.updateLasModificationTimestamp = true;
        return this;
    }

    public UpdateParameter<String> getNewStackId() {
        return newStackId;
    }

    public TerraformTemplateUpdateContext withNewStackId(String newStackId) {
        this.newStackId = new UpdateParameter<>(newStackId);
        return this;
    }

    public UpdateParameter<Long> getNewStackCreationTimestamp() {
        return newStackCreationTimestamp;
    }

    public TerraformTemplateUpdateContext withNewStackCreationTimestamp(Long newStackCreationTimestamp) {
        this.newStackCreationTimestamp = new UpdateParameter<>(newStackCreationTimestamp);
        return this;
    }

    public UpdateParameter<Long> getNewStackModificationTimestamp() {
        return newStackModificationTimestamp;
    }

    public TerraformTemplateUpdateContext withNewStackModificationTimestamp(Long newStackModificationTimestamp) {
        this.newStackModificationTimestamp = new UpdateParameter<>(newStackModificationTimestamp);
        return this;
    }

    public UpdateParameter<String> getNewErrorMessage() {
        return newErrorMessage;
    }

    public TerraformTemplateUpdateContext withNewErrorMessage(String newErrorMessage) {
        this.newErrorMessage = new UpdateParameter<>(newErrorMessage);
        return this;
    }

    public UpdateParameter<Map<String, Object>> getNewMetadata() {
        return newMetadata;
    }

    public TerraformTemplateUpdateContext withNewMetadata(Map<String, Object> newMetadata) {
        this.newMetadata = new UpdateParameter<>(newMetadata);
        return this;
    }

    public static class UpdateParameter<T> {
        private final T value;

        public UpdateParameter(T value) {
            this.value = value;
        }

        public T getValue() {
            return value;
        }
    }
}
