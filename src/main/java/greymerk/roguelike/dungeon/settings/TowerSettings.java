package greymerk.roguelike.dungeon.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import greymerk.roguelike.dungeon.towers.Tower;
import greymerk.roguelike.theme.ITheme;
import greymerk.roguelike.theme.Theme;
import greymerk.roguelike.theme.ThemeOak;
import greymerk.roguelike.util.EnumLookup;

public class TowerSettings {

    private Tower tower;
    private ITheme theme;

    public TowerSettings(Tower tower, ITheme theme) {
        this.tower = tower;
        this.theme = theme;
    }

    public TowerSettings(JsonElement e) {

        JsonObject data = e.getAsJsonObject();
        this.tower = data.has("type")
                ? EnumLookup.get(Tower.class, data.get("type").getAsString(), Tower.ROGUE, "tower type")
                : Tower.ROGUE;
        this.theme = data.has("theme") ? Theme.create(data.get("theme").getAsJsonObject()) : new ThemeOak();

    }

    public ITheme getTheme() {
        return this.theme;
    }

    public Tower getTower() {
        return this.tower;
    }
}
