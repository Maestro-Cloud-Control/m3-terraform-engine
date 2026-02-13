package team.syndicate.terraform.engine.terraform.integration.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeType;
import team.syndicate.terraform.engine.terraform.util.Utils;

import java.util.Arrays;
import java.util.Collection;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public enum TerraformVariableType {

    BOOL("bool", VariableStructureSubtype.PRIMITIVE, null, JsonNodeType.BOOLEAN) {
        @Override
        public boolean isCompatible(final TerraformVariableType otherType, final Object value) {
            if (otherType == BOOL) {
                return true;
            }
            if (otherType != STRING) {
                return false;
            }
            final String stringValue = (String) value;
            return stringValue.equalsIgnoreCase(Boolean.TRUE.toString()) || stringValue.equalsIgnoreCase(Boolean.FALSE.toString());
        }
    },
    NUMBER("number", VariableStructureSubtype.PRIMITIVE, null, JsonNodeType.NUMBER) {
        @Override
        public boolean isCompatible(final TerraformVariableType otherType, final Object value) {
            if (otherType == NUMBER) {
                return true;
            }
            if (otherType != STRING) {
                return false;
            }
            return isNumber((String) value);
        }

        private boolean isNumber(final String value) {
            if (Utils.isBlank(value)) {
                return false;
            }
            if (value.lastIndexOf(".") == (value.length() - 1)) {
                return false;
            }
            if (value.charAt(0) == '-') {
                if (value.length() == 1) {
                    return false;
                }
                return isNumber(value, 1);
            }
            return isNumber(value, 0);
        }

        private boolean isNumber(final String value, final int startingIndex) {
            int dotCount = 0;
            for (int i = startingIndex; i < value.length(); i++) {
                final char c = value.charAt(i);
                final boolean isDot = c == '.';
                if (isDot) {
                    dotCount++;
                } else if (!Character.isDigit(c)) {
                    return false;
                }
                if (dotCount > 1) {
                    return false;
                }
            }
            return true;
        }
    },
    STRING("string", VariableStructureSubtype.PRIMITIVE, null, JsonNodeType.STRING) {
        @Override
        public boolean isCompatible(TerraformVariableType otherType, Object value) {
            return otherType.structureSubtype == VariableStructureSubtype.PRIMITIVE;
        }
    },
    LIST("list", VariableStructureSubtype.COLLECTION, VariableStructureSubtype.PRIMITIVE, JsonNodeType.ARRAY) {
        @Override
        public boolean isCompatible(TerraformVariableType otherType, Object value) {
            return otherType.jsonNodeType == JsonNodeType.ARRAY;
        }
    },
    SET("set", VariableStructureSubtype.COLLECTION, VariableStructureSubtype.PRIMITIVE, JsonNodeType.ARRAY) {
        @Override
        public boolean isCompatible(TerraformVariableType otherType, Object value) {
            return otherType.jsonNodeType == JsonNodeType.ARRAY;
        }
    },
    MAP("map", VariableStructureSubtype.COLLECTION, VariableStructureSubtype.PRIMITIVE, JsonNodeType.OBJECT) {
        @Override
        public boolean isCompatible(TerraformVariableType otherType, Object value) {
            return otherType.jsonNodeType == JsonNodeType.OBJECT;
        }
    },
    TUPLE("tuple", VariableStructureSubtype.STRUCTURAL, VariableStructureSubtype.PRIMITIVE, JsonNodeType.ARRAY) {
        @Override
        public boolean isCompatible(TerraformVariableType otherType, Object value) {
            return otherType.jsonNodeType == JsonNodeType.ARRAY;
        }
    },
    COMPLEX(null, null, null, JsonNodeType.OBJECT) {
        @Override
        public boolean isCompatible(TerraformVariableType otherType, Object value) {
            return true;
        }
    };

    private final String terraformTypeName;
    private final VariableStructureSubtype structureSubtype;
    private final VariableStructureSubtype allowNestedSubtype;
    private final JsonNodeType jsonNodeType;

    TerraformVariableType(String terraformTypeName,
                          VariableStructureSubtype structureSubtype,
                          VariableStructureSubtype allowNestedSubtype,
                          JsonNodeType jsonNodeType) {
        this.terraformTypeName = terraformTypeName;
        this.structureSubtype = structureSubtype;
        this.allowNestedSubtype = allowNestedSubtype;
        this.jsonNodeType = jsonNodeType;
    }

    public static TerraformVariableType fromNode(final JsonNode node) {
        for (TerraformVariableType variableType : values()) {
            final boolean currentType = variableType.isCurrentType(node);
            if (currentType) {
                return variableType;
            }
        }
        return COMPLEX;
    }

    private boolean isCurrentType(final JsonNode node) {
        if (node == null || structureSubtype == null) {
            return true;
        }

        return switch (structureSubtype) {
            case PRIMITIVE -> jsonNodeType.equals(node.getNodeType());
            case STRUCTURAL, COLLECTION -> isCurrentNonPrimitiveType(node);
            default -> true;
        };
    }

    private boolean isCurrentNonPrimitiveType(final JsonNode node) {
        if (!jsonNodeType.equals(node.getNodeType())) {
            return false;
        }

        final Collection<JsonNodeType> allowedNestedTypes = Arrays.stream(values())
                .filter(type -> allowNestedSubtype.equals(type.structureSubtype))
                .map(type -> type.jsonNodeType)
                .collect(Collectors.toSet());
        for (JsonNode next : node) {
            if (!allowedNestedTypes.contains(next.getNodeType())) {
                return false;
            }
        }
        return true;
    }

    public static TerraformVariableType fromTypeName(final String typeDeclaration) {
        if (Utils.isBlank(typeDeclaration)) {
            return STRING;
        }

        final String type = typeDeclaration.replace("${", "")
                .replace("}", "");
        for (TerraformVariableType variableType : values()) {
            final boolean currentType = variableType.isCurrentType(type);
            if (currentType) {
                return variableType;
            }
        }
        return COMPLEX;
    }

    private boolean isCurrentType(final String typeDeclaration) {
        if (typeDeclaration == null || structureSubtype == null) {
            return true;
        }
        return switch (structureSubtype) {
            case PRIMITIVE -> terraformTypeName.equalsIgnoreCase(typeDeclaration);
            case COLLECTION, STRUCTURAL -> isCurrentNonPrimitiveType(typeDeclaration);
            default -> true;
        };
    }

    private boolean isCurrentNonPrimitiveType(final String typeDeclaration) {
        if (!typeDeclaration.startsWith(terraformTypeName)) {
            return false;
        }
        final String allowedNestedSubtypes = getAllowedNestedSubtypes();
        final String typeDeclarationPattern = getTypeDeclaration(allowedNestedSubtypes);
        return Pattern.compile(typeDeclarationPattern).matcher(typeDeclaration).matches();
    }

    private String getTypeDeclaration(final String allowedNestedSubtypes) {
        return switch (structureSubtype) {
            case COLLECTION ->
                    String.format(structureSubtype.declarationPattern, terraformTypeName, allowedNestedSubtypes);
            case STRUCTURAL ->
                    String.format(structureSubtype.declarationPattern, terraformTypeName, allowedNestedSubtypes, allowedNestedSubtypes);
            default -> throw new IllegalArgumentException();
        };
    }

    private String getAllowedNestedSubtypes() {
        return Arrays.stream(values())
                .filter(type -> Objects.nonNull(type.structureSubtype))
                .filter(type -> allowNestedSubtype.equals(type.structureSubtype))
                .map(type -> type.terraformTypeName)
                .collect(Collectors.joining("|", "(", ")"));
    }

    public abstract boolean isCompatible(final TerraformVariableType otherType, final Object value);

    private enum VariableStructureSubtype {
        PRIMITIVE(null),
        COLLECTION("%s\\(%s{1}\\)"),
        STRUCTURAL("%s\\(\\[%s(,\\s*%s)*\\]\\)");

        private final String declarationPattern;

        VariableStructureSubtype(String declarationPattern) {
            this.declarationPattern = declarationPattern;
        }
    }
}
