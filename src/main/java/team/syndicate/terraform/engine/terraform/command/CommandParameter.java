package team.syndicate.terraform.engine.terraform.command;

class CommandParameter {

    private final String name;
    private final String value;
    private final boolean optional;

    private CommandParameter(String name, String value) {
        this(name, value, false);
    }

    private CommandParameter(String name, String value, boolean optional) {
        this.name = name;
        this.value = value;
        this.optional = optional;
    }

    static CommandParameter param(String name, String value) {
        return new CommandParameter(name, value);
    }

    static CommandParameter flag(String name) {
        return new CommandParameter(name, null);
    }

    static CommandParameter value(String value) {
        return new CommandParameter(null, value);
    }

    static CommandParameter optional(String name, String value) {
        return new CommandParameter(name, value, true);
    }

    String getName() {
        return name;
    }

    String getValue() {
        return value;
    }

    public boolean isOptional() {
        return optional;
    }
}
