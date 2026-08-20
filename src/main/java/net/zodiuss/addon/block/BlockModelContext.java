package net.zodiuss.addon.block;

public record BlockModelContext(
        String blockModel,
        String horizontalModel,
        String innerModel,
        String outerModel,
        String postModel,
        String sideModel,
        String topModel,
        String fullModel,
        String litModel
) {
    public static BlockModelContext of(String blockModel) {
        return new BlockModelContext(
                blockModel,
                blockModel,
                blockModel,
                blockModel,
                blockModel,
                blockModel,
                blockModel,
                blockModel,
                blockModel
        );
    }
}
