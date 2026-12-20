package Do;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.jsoup.nodes.Element;

import static utils.StringUtils.*;

@Log4j2
@Data
@NoArgsConstructor
public class CollectionDo {
    private int id;                       // CollectionDesignId
    private String nameZh;                // CollectionName（XML 无英文名，只有中文名）
    private int minCombo;                 // MinCombo
    private int maxCombo;                 // MaxCombo
    private String enhancementType;       // EnhancementType
    private float baseEnhancementValue;   // BaseEnhancementValue（有小数，如 0.7）
    private float stepEnhancementValue;   // StepEnhancementValue（同上）
    private String triggerType;           // TriggerType
    private int baseChance;               // BaseChance
    private String abilityName;           // AbilityName
    private String description;           // CollectionDescription
    private int iconSpriteId;             // IconSpriteId


    /**
     * 从 Jsoup 的 CollectionDesign 元素解析。
     */
    public static CollectionDo parse(Element el) {
        CollectionDo c = new CollectionDo();
        c.id = parseInt(el.attr("CollectionDesignId"));
        c.nameZh = el.attr("CollectionName");
        c.minCombo = parseInt(el.attr("MinCombo"));
        c.maxCombo = parseInt(el.attr("MaxCombo"));
        c.enhancementType = el.attr("EnhancementType");
        c.baseEnhancementValue = parseFloat(el.attr("BaseEnhancementValue"));
        c.stepEnhancementValue = parseFloat(el.attr("StepEnhancementValue"));
        c.triggerType = el.attr("TriggerType");
        c.baseChance = parseInt(el.attr("BaseChance"));
        c.abilityName = el.attr("AbilityName");
        c.description = el.attr("CollectionDescription");
        c.iconSpriteId = parseInt(el.attr("IconSpriteId"));
        return c;
    }

    /**
     * 以 String 形式获取全数据，次序重要，与 {@link #getHeader4Str()} 一一对应。
     */
    public String[] getData4Str() {
        return new String[]{
                String.valueOf(id),
                nameZh,
                String.valueOf(minCombo),
                String.valueOf(maxCombo),
                enhancementType,
                String.valueOf(baseEnhancementValue),
                String.valueOf(stepEnhancementValue),
                triggerType,
                String.valueOf(baseChance),
                abilityName,
                description,
                String.valueOf(iconSpriteId)
        };
    }

    public static String[] getHeader4Str() {
        return new String[]{
                "ID", "中文名",
                "至少羁绊数", "最多羁绊数",
                "增益类型", "基础增益值", "每级增加",
                "触发类型", "基础概率",
                "技能名", "描述", "图标ID"
        };
    }

    @Override
    public String toString() {
        return nameZh;
    }
}
