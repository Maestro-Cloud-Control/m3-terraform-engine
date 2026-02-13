package team.syndicate.terraform.engine.terraform.util;

import team.syndicate.terraform.engine.terraform.command.ConsoleCommandResult;
import team.syndicate.terraform.engine.terraform.command.IConsoleCommand;
import team.syndicate.terraform.engine.terraform.exception.PipelineCommandFailureException;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.utils.FileUtils;
import team.syndicate.terraform.engine.utils.StringUtils;

import java.io.File;
import java.security.SecureRandom;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

public class Utils {

    public static final String LOCK_FILE = ".terraform.lock.hcl";
    public static final String PLAN_FILE = "m3_plan.tfplan";
    public static final String STATE_FILE = "m3_terraform.tfstate";
    public static final String PLAN_DESTROY_FILE = "m3_destroy.tfplan";
    public static final String VAR_FILE = "m3_vars.tfvars.json";
    public static final String BACKEND_FILE = "backend.tf";
    public static final String BACKEND_FILE_CONTENT = String.format(Utils.BACKEND_FILE_PATTERN, Utils.STATE_FILE);

    private static final String BACKEND_FILE_PATTERN = """
            terraform {
              backend "local" {
                path = "%s"
              }
            }""";

    private static final char[] GENERATION_SOURCE_SYMBOLS = ("abcdefghijklmnopqrstuvxyz" // a-z
            + "ABCDEFGHIJKLMNOPQRSTUVWXYZ" // A-Z
            + "0123456789" // 0-9
            + ".!-"
    ).toCharArray();
    private static final Random RANDOM = new SecureRandom();

    private static final String ERROR_MESSAGE_PATTERN = "Console command %s failed with exit code %d";
    private static final String ERROR_DETAILS_MESSAGE_PATTERN = ERROR_MESSAGE_PATTERN + ". Error output: %s";

    private Utils() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static String getExecutionDirectoryPath(final String workingDirectory, final TerraformPipeLineContext context) {
        final IContextExtension contextExtension = context.getContextExtension();
        final String tenantPart = Optional.ofNullable(contextExtension).map(IContextExtension::getExecutionDirectoryPath).orElse(context.getTenantName());
        final ITerraformTemplateInfo template = context.getTemplate();
        final ITerraformStackInfo stack = context.getStack();
        final String stackPathPart = Optional.ofNullable(stack).map(ITerraformStackInfo::getStackId).orElse("base");

        return String.join(File.separator, workingDirectory, tenantPart, template.getName(), stackPathPart);
    }

    public static boolean isBlank(String string) {
        return string == null || string.isBlank();
    }

    public static boolean isNotBlank(String string) {
        return !isBlank(string);
    }

    public static boolean isEmpty(Map<?, ?> map) {
        return map == null || map.isEmpty();
    }

    public static boolean isNotEmpty(Map<?, ?> map) {
        return !isEmpty(map);
    }

    public static boolean isEmpty(Collection<?> collection) {
        return Optional.ofNullable(collection).map(Collection::isEmpty).orElse(true);
    }

    public static boolean isNotEmpty(Collection<?> collection) {
        return !isEmpty(collection);
    }

    public static void isPositive(final int value, final String paramName) {
        if (value <= 0) {
            throw new IllegalArgumentException(String.format("%s must be a positive integer", paramName));
        }
    }

    public static String generateRandomSecret(final int length) {
        isPositive(length, "length");
        return RANDOM.ints(length, 0, GENERATION_SOURCE_SYMBOLS.length)
                .map(operand -> GENERATION_SOURCE_SYMBOLS[operand])
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }

    public static String extractPipelineError(final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        for (final Map.Entry<IConsoleCommand, ConsoleCommandResult> entry : pipeLineResults.entrySet()) {
            final ConsoleCommandResult result = entry.getValue();
            if (!result.isSuccessful()) {
                return FileUtils.extractFirstError(result.getErrorFilePath());
            }
        }
        return "Unknown error occurred during pipeline execution";
    }

    public static String extractErrorMessage(final Exception e) {
        if (e instanceof PipelineCommandFailureException commandFailureException) {
            if (StringUtils.isNotBlank(commandFailureException.getError())) {
                return String.format(ERROR_DETAILS_MESSAGE_PATTERN,
                        commandFailureException.getCommand(),
                        commandFailureException.getErrorCode(),
                        commandFailureException.getError());
            }
            return String.format(ERROR_MESSAGE_PATTERN,
                    commandFailureException.getCommand(),
                    commandFailureException.getErrorCode());
        }
        return e.getMessage();
    }
}
