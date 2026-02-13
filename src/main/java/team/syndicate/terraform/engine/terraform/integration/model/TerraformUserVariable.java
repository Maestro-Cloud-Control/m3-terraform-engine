package team.syndicate.terraform.engine.terraform.integration.model;

import java.util.Objects;

public class TerraformUserVariable {

    private String name;
    private TerraformVariableType type;
    private Object value;
    private boolean secured;

    public String getName() {
        return name;
    }

    public TerraformUserVariable withName(String name) {
        this.name = name;
        return this;
    }

    public TerraformVariableType getType() {
        return type;
    }

    public TerraformUserVariable withType(TerraformVariableType type) {
        this.type = type;
        return this;
    }

    public Object getValue() {
        return value;
    }

    public TerraformUserVariable withValue(Object value) {
        this.value = value;
        return this;
    }

    public boolean isSecured() {
        return secured;
    }

    public void secure() {
        this.value = null;
        this.secured = true;
    }

    public void unsecure(Object value) {
        this.value = value;
        this.secured = false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TerraformUserVariable that = (TerraformUserVariable) o;
        return secured == that.secured && Objects.equals(name, that.name) && type == that.type && Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, type, value, secured);
    }
}
