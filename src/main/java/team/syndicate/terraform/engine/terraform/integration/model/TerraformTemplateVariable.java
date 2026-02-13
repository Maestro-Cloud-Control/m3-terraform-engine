package team.syndicate.terraform.engine.terraform.integration.model;

import java.util.Objects;

public class TerraformTemplateVariable {
    
    private String name;
    private TerraformVariableType type;
    private Object defaultValue;
    private String description;
    private boolean sensitive;
    private boolean secured;

    public String getName() {
        return name;
    }

    public TerraformTemplateVariable withName(String name) {
        this.name = name;
        return this;
    }

    public TerraformVariableType getType() {
        return type;
    }

    public TerraformTemplateVariable withType(TerraformVariableType type) {
        this.type = type;
        return this;
    }

    public Object getDefaultValue() {
        return defaultValue;
    }

    public TerraformTemplateVariable withDefaultValue(Object defaultValue) {
        this.defaultValue = defaultValue;
        return this;
    }

    public String getDescription() {
        return description;
    }

    public TerraformTemplateVariable withDescription(String description) {
        this.description = description;
        return this;
    }

    public boolean isSensitive() {
        return sensitive;
    }

    public TerraformTemplateVariable withSensitive(boolean sensitive) {
        this.sensitive = sensitive;
        return this;
    }

    public boolean isSecured() {
        return secured;
    }

    public void secure() {
        this.defaultValue = null;
        this.secured = true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TerraformTemplateVariable that = (TerraformTemplateVariable) o;
        return sensitive == that.sensitive && secured == that.secured && Objects.equals(name, that.name) && type == that.type && Objects.equals(defaultValue, that.defaultValue) && Objects.equals(description, that.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, type, defaultValue, description, sensitive, secured);
    }
}
