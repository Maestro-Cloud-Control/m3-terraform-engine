package team.syndicate.terraform.engine.terraform.integration.model;

public enum TemplateFormat {

    HCL(".tf");

    private final String fileExtension;

    TemplateFormat(String fileExtension) {
        this.fileExtension = fileExtension;
    }

    public String getFileExtension() {
        return fileExtension;
    }
}
