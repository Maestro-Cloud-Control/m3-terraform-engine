package team.syndicate.terraform.engine.management.integration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTaskExecutor;
import team.syndicate.terraform.engine.management.template.ITerraformTemplateStorageManager;
import team.syndicate.terraform.engine.management.template.ITerraformTemplateStorageManagerProvider;
import team.syndicate.terraform.engine.management.template.SupportCreateTemplateCopy;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;

import java.util.Map;

@Component
public class CreateInternalTemplateCopyTaskExecutor implements ITerraformEngineTaskExecutor<TerraformTemplateStorageInfo> {

    private final ITerraformTemplateStorageManagerProvider managerProvider;

    @Autowired
    public CreateInternalTemplateCopyTaskExecutor(ITerraformTemplateStorageManagerProvider managerProvider) {
        this.managerProvider = managerProvider;
    }

    @Override
    public TerraformTemplateStorageInfo executeTask(final ExecuteTerraformTaskRequest taskRequest) {
        final Map<String, Object> metadata = taskRequest.getMetadata();
        final TerraformTemplateStorageType terraformTemplateStorageType = TerraformTemplateStorageType.fromName(
                        (String) metadata.get("storageType"))
                .orElseThrow(() -> new IllegalArgumentException("Unsupported storage type"));
        final ITerraformTemplateStorageManager storageManager = managerProvider.provideStorageManager(terraformTemplateStorageType);
        if (storageManager instanceof SupportCreateTemplateCopy supportCreateTemplateCopyManager) {
            return supportCreateTemplateCopyManager.createInternalCopy(taskRequest.getTenantName(), taskRequest.getTemplateName(),
                    (Map<String, Object>) taskRequest.getMetadata().get("storageInfo"));
        }
        throw new IllegalStateException("Storage manager does not support the creation of an internal copy of the template");
    }

    @Override
    public String getTask() {
        return "CREATE_COPY";
    }
}
