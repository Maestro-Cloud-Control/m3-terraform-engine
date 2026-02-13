package team.syndicate.terraform.engine.terraform.integration.model;

import java.util.Map;
import java.util.Set;

public interface ITerraformStackInfo {

    String getStackId();

    TemplateStatus getStatus();

    void setStatus(TemplateStatus status);

    Set<String> getProviders();

    void setProviders(Set<String> providers);

    Map<String, TerraformUserVariable> getVariables();

    void setVariables(Map<String, TerraformUserVariable> variables);

    String getSubDirectory();

    void setSubDirectory(String subDirectory);

    long getCreationTimestamp();

    long getLastModificationTimestamp();

    void setLastModificationTimestamp(long lastModificationTimestamp);

    void setOutput(Map<String, Object> output);

    Map<String, Object> getMetadata();

    void setMetadata(Map<String, Object> metadata);

    String getErrorMessage();

    void setErrorMessage(String errorMessage);
}
