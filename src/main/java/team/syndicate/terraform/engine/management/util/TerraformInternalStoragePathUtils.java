package team.syndicate.terraform.engine.management.util;

import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.utils.CollectionUtils;
import team.syndicate.terraform.engine.utils.StringUtils;

import java.util.Map;
import java.util.Optional;

public final class TerraformInternalStoragePathUtils {

    private static final String DELIMITER = "/";
    private static final String BASE_DIR_NAME = "base";
    private static final String TEMPLATE_DIR_NAME = "template";
    private static final String EXECUTION_FILES_DIR_NAME = "execution-files";
    private static final String LOG_DIR_NAME = "logs";
    private static final String RESOURCE_DIR_NAME = "resources";
    private static final String LOG_FILE_NAME_PATTERN = "%s.txt";
    private static final String RESOURCES_FILE_NAME_PATTERN = "%s_resources.txt";

    private TerraformInternalStoragePathUtils() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static String getBaseTemplateFilePath(final ITerraformTemplateInfo terraformTemplate) {
        return String.join(DELIMITER, getBaseSubDirectoryPath(terraformTemplate, TEMPLATE_DIR_NAME),
                terraformTemplate.getTemplateFileName());
    }

    public static String getBaseTemplateFilePath(final String tenantName, final String templateName, final String fileName) {
        return String.join(DELIMITER, getDirectoryPath(tenantName, templateName, null), TEMPLATE_DIR_NAME, fileName);
    }

    public static String getBaseTemplateDirectoryPath(final TerraformPipeLineContext context) {
        return getBaseSubDirectoryPath(context, TEMPLATE_DIR_NAME);
    }

    public static String getBaseTemplateDirectoryPath(final String tenantName, final String templateName) {
        return String.join(DELIMITER, getRootTemplateDirectoryPath(tenantName, templateName), BASE_DIR_NAME);
    }

    public static String getTemplateDirectoryPath(final TerraformPipeLineContext context) {
        return getSubDirectoryPath(context, TEMPLATE_DIR_NAME);
    }

    public static String getBaseExecutionDirectoryPath(final ITerraformTemplateInfo terraformTemplate) {
        return getBaseSubDirectoryPath(terraformTemplate, EXECUTION_FILES_DIR_NAME);
    }

    public static String getBaseExecutionFilePath(final TerraformPipeLineContext context, final String fileName) {
        String baseSubDirectoryPath = getBaseSubDirectoryPath(context, EXECUTION_FILES_DIR_NAME);
        return String.join(DELIMITER, baseSubDirectoryPath, fileName);
    }

    public static String getExecutionFilePath(final TerraformPipeLineContext context, final String fileName) {
        final String subDirectoryPath = getSubDirectoryPath(context, EXECUTION_FILES_DIR_NAME);
        return String.join(DELIMITER, subDirectoryPath, fileName);
    }

    public static String getResourcesFilePath(final TerraformPipeLineContext context) {
        final String resourcesSubDirectoryPath = getSubDirectoryPath(context, RESOURCE_DIR_NAME);
        final String resourcesFileName = String.format(RESOURCES_FILE_NAME_PATTERN, context.getTemplateName());
        return String.join(DELIMITER, resourcesSubDirectoryPath, resourcesFileName);
    }

    public static String getLogFilePath(final TerraformPipeLineContext context, final String command) {
        final String logSubDirectoryPath = getSubDirectoryPath(context, LOG_DIR_NAME);
        final String logFileName = String.format(LOG_FILE_NAME_PATTERN, command.toLowerCase());
        return String.join(DELIMITER, logSubDirectoryPath, command, logFileName);
    }

    public static String getPaasBaseTemplatePath(final ITerraformTemplateInfo terraformTemplate, final String serviceName) {
        final String baseDirectoryPath = getDirectoryPath(PaasUtils.getFileStoragePaasDirectory(serviceName), terraformTemplate.getName(), null);
        return String.join(DELIMITER, baseDirectoryPath, TEMPLATE_DIR_NAME, terraformTemplate.getTemplateFileName());
    }

    public static String getPaasTemplateDirectoryPath(final ITerraformTemplateInfo terraformTemplate, final String serviceName) {
        final String baseDirectoryPath = getDirectoryPath(PaasUtils.getFileStoragePaasDirectory(serviceName), terraformTemplate.getName(), null);
        return String.join(DELIMITER, baseDirectoryPath, TEMPLATE_DIR_NAME);
    }

    public static String getPaasBaseExecutionDirectoryPath(final ITerraformTemplateInfo terraformTemplate, final String serviceName) {
        final String baseDirectoryPath = getDirectoryPath(PaasUtils.getFileStoragePaasDirectory(serviceName), terraformTemplate.getName(), null);
        return String.join(DELIMITER, baseDirectoryPath, EXECUTION_FILES_DIR_NAME);
    }

    public static String getPaasBaseDirectoryPath(final ITerraformTemplateInfo terraformTemplate, final String serviceName) {
        return getDirectoryPath(PaasUtils.getFileStoragePaasDirectory(serviceName), terraformTemplate.getName(), null);
    }

    public static String getCustomBaseTemplateFilePath(final String customPath, final String templateName, final String fileName) {
        return String.join(DELIMITER, getDirectoryPath(customPath, templateName, null), TEMPLATE_DIR_NAME, fileName);
    }

    public static String getCustomBaseTemplateDirectoryPath(final String customPath, final String templateName) {
        return String.join(DELIMITER, getRootTemplateDirectoryPath(customPath, templateName), BASE_DIR_NAME);
    }

    private static String getSubDirectoryPath(final TerraformPipeLineContext context, final String subDirectory) {
        return String.join(DELIMITER, getDirectoryPath(context), subDirectory);
    }

    private static String getBaseSubDirectoryPath(final TerraformPipeLineContext context, final String subDirectory) {
        return String.join(DELIMITER, getBaseDirectoryPath(context), subDirectory);
    }

    private static String getBaseSubDirectoryPath(final ITerraformTemplateInfo terraformTemplate, final String subDirectory) {
        return String.join(DELIMITER, getBaseDirectoryPath(terraformTemplate), subDirectory);
    }

    private static String getBaseDirectoryPath(final TerraformPipeLineContext context) {
        final String tenantPart = getTemplateSourceOwner(context);
        final ITerraformTemplateInfo template = context.getTemplate();
        return getDirectoryPath(tenantPart, template, null);
    }

    private static String getBaseDirectoryPath(final ITerraformTemplateInfo terraformTemplate) {
        return getDirectoryPath(terraformTemplate.getTenantName(), terraformTemplate.getName(), null);
    }

    public static String getDirectoryPath(final TerraformPipeLineContext context) {
        final String tenantPart = getStackStorageOwner(context);
        final ITerraformTemplateInfo template = context.getTemplate();
        final ITerraformStackInfo stack = context.getStack();
        return getDirectoryPath(tenantPart, template, stack);
    }

    private static String getDirectoryPath(final String tenantName,
                                           final ITerraformTemplateInfo template,
                                           final ITerraformStackInfo stack) {
        return getDirectoryPath(tenantName, template.getName(),
                Optional.ofNullable(stack).map(ITerraformStackInfo::getStackId).orElse(BASE_DIR_NAME));
    }

    private static String getDirectoryPath(final String tenantName,
                                           final String templateName,
                                           final String stackId) {
        return String.join(DELIMITER, getRootTemplateDirectoryPath(tenantName, templateName), getStackPathPart(stackId));
    }

    public static String getRootTemplateDirectoryPath(final String tenantName,
                                                      final String templateName) {
        return String.join(DELIMITER, tenantName, templateName);
    }

    private static String getStackPathPart(final String stackId) {
        if (StringUtils.isBlank(stackId)) {
            return BASE_DIR_NAME;
        }
        return stackId;
    }

    private static String getTemplateSourceOwner(final TerraformPipeLineContext context) {
        final ITerraformTemplateInfo template = context.getTemplate();
        if (template != null && template.isSystem()) {
            final String basePath = getSystemTemplateBasePath(template);
            if (StringUtils.isNotBlank(basePath)) {
                return basePath;
            }
        }
        final IContextExtension contextExtension = context.getContextExtension();
        return Optional.ofNullable(contextExtension)
                .map(IContextExtension::getFileStorageDirectoryPath)
                .orElse(context.getTenantName());
    }

    private static String getStackStorageOwner(final TerraformPipeLineContext context) {
        final IContextExtension contextExtension = context.getContextExtension();
        return Optional.ofNullable(contextExtension)
                .map(IContextExtension::getFileStorageDirectoryPath)
                .orElse(context.getTenantName());
    }

    public static String getSystemTemplateBasePath(final ITerraformTemplateInfo systemTemplate) {
        final Map<String, Object> metadata = systemTemplate.getMetadata();
        return getSystemTemplateBasePath(metadata);
    }

    public static String getSystemTemplateBasePath(final Map<String, Object> metadata) {
        if (CollectionUtils.isEmpty(metadata)) {
            return null;
        }

        final Object basePathObj = metadata.get("basePath");
        if (basePathObj instanceof String basePathStr) {
            return basePathStr;
        }
        return null;
    }
}
