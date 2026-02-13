package team.syndicate.terraform.engine.management.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

public class TerraformStateFileDto {

    private long version;
    @JsonProperty("terraform_version")
    private String terraformVersion;
    private List<TerraformStateFileResourceDto> resources;

    public long getVersion() {
        return version;
    }

    public String getTerraformVersion() {
        return terraformVersion;
    }

    public List<TerraformStateFileResourceDto> getResources() {
        return resources;
    }

    public static class TerraformStateFileResourceDto {

        private String mode;
        private String type;
        private String name;
        private String provider;
        private List<TerraformStateFileResourceInstance> instances;

        public String getMode() {
            return mode;
        }

        public String getType() {
            return type;
        }

        public String getName() {
            return name;
        }

        public String getProvider() {
            return provider;
        }

        public List<TerraformStateFileResourceInstance> getInstances() {
            return instances;
        }
    }

    public static class TerraformStateFileResourceInstance {
        private Map<String, Object> attributes;

        public Map<String, Object> getAttributes() {
            return attributes;
        }
    }

}
