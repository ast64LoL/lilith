package ru.lilith;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** Вечные дары. Порядок в списке = порядок получения. */
public enum Gift {
    MAGNET("soul_magnet", "Магнит душ", "предметы и опыт летят к тебе", 0x8a4fd1),
    VAMPIRE("reaper", "Жатва", "убийство лечит 2 сердца", 0xb0203a),
    DOUBLE_JUMP("demon_jump", "Двойной прыжок", "второй прыжок в воздухе", 0xd878c8),
    VEIN("vein", "Жадность демона", "руда ломается целой жилой", 0xe0b040),
    FEATHER("no_fall", "Мягкие лапки", "нет урона от падения", 0xc8c0e8),
    THORNS("dark_thorns", "Шипы тьмы", "обидчик получает твой урон назад", 0x50305f),
    LAVA("lava_step", "Адская поступь", "лава под ногами твердеет", 0xe06020),
    GARDEN("garden", "Цветение", "растения рядом растут быстрее", 0x60b060),
    WINGS("night_wings", "Крылья ночи", "полёт как в креативе", 0x302050);

    public final String id, title, about;
    public final StatusEffect effect;

    Gift(String id, String title, String about, int color) {
        this.id = id;
        this.title = title;
        this.about = about;
        this.effect = new GiftEffect(color);
    }

    private static class GiftEffect extends StatusEffect {
        GiftEffect(int color) { super(StatusEffectCategory.BENEFICIAL, color); }
    }
}
