package com.tinyfishing.item;

public record CodexEntryDefinition(
    String id,
    String displayName,
    String iconPath,
    String nameKey
) {
    public String silhouettePath() {
        return "UI/Custom/TinyFishing/Silhouettes/" + id + ".png";
    }
}
