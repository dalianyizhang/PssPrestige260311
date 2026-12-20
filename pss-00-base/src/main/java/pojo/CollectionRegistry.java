package pojo;

import Do.CollectionDo;
import lombok.extern.log4j.Log4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Collection 动态注册表。
 *
 * <p>负责解析 ListAllCollectionDesigns 接口返回的 HTML（内嵌 XML），
 * 建立 collectionId -> CollectionDo 的映射，供全应用查询。</p>
 *
 * <p>加载完成后，byId 和 all 均为不可变集合；重新 load 会原子替换引用，
 * 因此 {@link #getById(int)} 与 {@link #getAll()} 是无锁安全的。</p>
 */
@Log4j
public class CollectionRegistry {

    /**
     * 兜底对象，避免下游 NullPointerException。id = -1，nameZh = "未知"。
     */
    private static final CollectionDo UNKNOWN = createUnknown();

    /**
     * ID -> CollectionDo，加载后不可变；整体替换实现原子发布。
     */
    private static volatile Map<Integer, CollectionDo> byId = Map.of();

    /**
     * 全部 CollectionDo，顺序与 XML 中一致，加载后不可变。
     */
    private static volatile List<CollectionDo> all = List.of();

    /**
     * 记录已告警过的缺失 ID，避免同一 ID 反复刷屏。
     */
    private static final Set<Integer> warnedIds = ConcurrentHashMap.newKeySet();

    private CollectionRegistry() {
        // 工具类，禁止实例化
    }

    private static CollectionDo createUnknown() {
        CollectionDo c = new CollectionDo();
        c.setId(-1);
        c.setNameZh("未知");
        return c;
    }

    /**
     * 从 ListAllCollectionDesigns 接口返回的 HTML 中解析并注册。
     *
     * <p>解析失败（空 html、无效页面、找不到根节点）时保留原有注册表，
     * 并输出日志，不会抛异常打断主流程。</p>
     *
     * @param html 接口返回的原始 HTML 字符串（内含 XML）
     */
    public static void loadFromHtml(String html) {
        if (html == null || html.isBlank()) {
            log.warn("CollectionRegistry: html 为空，保留原有注册表");
            return;
        }

        // 与 CrawlPrestigeInfo / CrawlCrewsInfo 相同的无效页判据
        boolean isInvalid = html.matches("[\\s\\S]*Invalid[\\s\\S]*");
        boolean isUnAccessed = html.matches("[\\s\\S]*访问错误[\\s\\S]*");
        if (isInvalid || isUnAccessed) {
            log.warn("CollectionRegistry: 页面无效 (Invalid={}, 访问错误={})，保留原有注册表");
            return;
        }

        try {
            Document document = Jsoup.parse(html);
            Element root = document.select("div[id=webkit-xml-viewer-source-xml] *").first();
            if (root == null) {
                log.warn("CollectionRegistry: 未找到 xml 根节点，保留原有注册表");
                return;
            }

            Elements elements = root.select("CollectionDesign");
            if (elements.isEmpty()) {
                log.warn("CollectionRegistry: 未解析到任何 CollectionDesign，保留原有注册表");
                return;
            }

            // 先构建到局部变量，全部成功后再一次性替换 volatile 引用
            Map<Integer, CollectionDo> tempById = new HashMap<>(elements.size());
            List<CollectionDo> tempAll = new ArrayList<>(elements.size());

            for (Element el : elements) {
                try {
                    CollectionDo c = CollectionDo.parse(el);
                    if (tempById.put(c.getId(), c) != null) {
                        log.warn("CollectionRegistry: 出现重复的 CollectionDesignId={}，后者覆盖前者" + c.getId());
                    }
                    tempAll.add(c);
                } catch (Exception e) {
                    // 单条解析失败不阻塞整批，但记录日志便于排查
                    log.warn("CollectionRegistry: 解析某条 CollectionDesign 失败，跳过。id={}", e);
                }
            }

            if (tempAll.isEmpty()) {
                log.warn("CollectionRegistry: 所有记录均解析失败，保留原有注册表");
                return;
            }

            byId = Collections.unmodifiableMap(tempById);
            all = Collections.unmodifiableList(tempAll);
            warnedIds.clear();

            log.info("CollectionRegistry: 加载完成，共 {} 条" + tempAll.size());
        } catch (Exception e) {
            log.error("CollectionRegistry: 解析失败，保留原有注册表", e);
        }
    }

    /**
     * 按 collectionId 查询。查不到时返回 {@link #UNKNOWN}，不会返回 null。
     *
     * <p>如果注册表已加载过、且该 ID 首次查不到，会打一条 warn 日志，
     * 便于及时发现官网新增了未知 Collection。</p>
     *
     * @param id CollectionDesignId
     * @return 对应的 CollectionDo，或 UNKNOWN
     */
    public static CollectionDo getById(int id) {
        CollectionDo c = byId.get(id);
        if (c != null) {
            return c;
        }
        // 只有注册表已加载时，缺失才值得告警；避免同一 ID 反复刷屏
        if (!byId.isEmpty() && warnedIds.add(id)) {
            log.warn("CollectionRegistry: 未找到 collectionId={}，返回 UNKNOWN" + id);
        }
        return UNKNOWN;
    }

    /**
     * 返回全部 CollectionDo，顺序与 XML 中一致。
     *
     * <p>返回的 List 不可变；如需变更请先拷贝。</p>
     */
    public static List<CollectionDo> getAll() {
        return all;
    }

    /**
     * 当前注册表是否已加载（至少包含一条记录）。
     * 便于上层在调用前做前置判断。
     */
    public static boolean isLoaded() {
        return !byId.isEmpty();
    }
}