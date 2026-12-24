package com.mosquee.service;

import com.mosquee.dao.AnnouncementDao;
import com.mosquee.dao.ContentItemDao;
import com.mosquee.dao.IqamaRuleDao;
import com.mosquee.dao.SettingDao;
import com.mosquee.model.Announcement;
import com.mosquee.model.ContentCategory;
import com.mosquee.model.ContentItem;
import com.mosquee.model.IqamaMode;
import com.mosquee.model.IqamaRule;
import com.mosquee.model.PrayerName;
import com.mosquee.util.JsonUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Exporte et importe tous les reglages de la mosquee au format JSON versionne.
 */
public class ConfigExportService {

    public static final int CURRENT_EXPORT_VERSION = 1;

    private final SettingDao settingDao;
    private final IqamaRuleDao iqamaRuleDao;
    private final ContentItemDao contentItemDao;
    private final AnnouncementDao announcementDao;
    private final AuditService auditService;

    public ConfigExportService(
            SettingDao settingDao,
            IqamaRuleDao iqamaRuleDao,
            ContentItemDao contentItemDao,
            AnnouncementDao announcementDao,
            AuditService auditService
    ) {
        this.settingDao = settingDao;
        this.iqamaRuleDao = iqamaRuleDao;
        this.contentItemDao = contentItemDao;
        this.announcementDao = announcementDao;
        this.auditService = auditService;
    }

    /**
     * Exporte la configuration complete vers un fichier JSON avec numero de version.
     */
    public void exportToFile(Path targetFile, String actor) throws IOException {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("exportVersion", CURRENT_EXPORT_VERSION);
        root.put("exportedAt", Instant.now().toString());
        root.put("settings", settingDao.findAllAsMap());

        List<Map<String, Object>> iqamaList = new ArrayList<>();
        for (IqamaRule rule : iqamaRuleDao.findAll().values()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("prayerName", rule.prayerName().name());
            r.put("mode", rule.mode().name());
            r.put("offsetMinutes", rule.offsetMinutes());
            r.put("fixedTime", rule.fixedTime() != null ? rule.fixedTime().toString() : null);
            iqamaList.add(r);
        }
        root.put("iqamaRules", iqamaList);

        List<Map<String, Object>> contentList = new ArrayList<>();
        for (ContentItem item : contentItemDao.findAll()) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("category", item.category().name());
            c.put("arabicText", item.arabicText());
            c.put("translationFr", item.translationFr());
            c.put("sourceRef", item.sourceRef());
            c.put("active", item.active());
            c.put("displayOrder", item.displayOrder());
            contentList.add(c);
        }
        root.put("contents", contentList);

        List<Map<String, Object>> announcementList = new ArrayList<>();
        for (Announcement ann : announcementDao.findAll()) {
            Map<String, Object> a = new LinkedHashMap<>();
            a.put("title", ann.title());
            a.put("body", ann.body());
            a.put("startDate", ann.startDate().toString());
            a.put("endDate", ann.endDate().toString());
            a.put("priority", ann.priority());
            a.put("active", ann.active());
            announcementList.add(a);
        }
        root.put("announcements", announcementList);

        Files.writeString(targetFile, JsonUtil.toPrettyJson(root), StandardCharsets.UTF_8);
        auditService.log(actor, "EXPORT_CONFIG", "config", "v" + CURRENT_EXPORT_VERSION, null, targetFile.getFileName().toString());
    }

    /**
     * Importe un fichier JSON exporte precedemment en verifiant le numero de version.
     */
    @SuppressWarnings("unchecked")
    public void importFromFile(Path sourceFile, String actor) throws IOException {
        String json = Files.readString(sourceFile, StandardCharsets.UTF_8);
        Object parsed = JsonUtil.parse(json);
        if (!(parsed instanceof Map<?, ?> rawRoot)) {
            throw new IllegalArgumentException("Format de fichier JSON invalide.");
        }

        Object versionObj = rawRoot.get("exportVersion");
        if (!(versionObj instanceof Number num) || num.intValue() > CURRENT_EXPORT_VERSION || num.intValue() < 1) {
            throw new IllegalArgumentException("Version de configuration non supportee : " + versionObj);
        }

        if (rawRoot.get("settings") instanceof Map<?, ?> rawSettings) {
            Map<String, String> settingsMap = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : rawSettings.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    settingsMap.put(entry.getKey().toString(), entry.getValue().toString());
                }
            }
            settingDao.upsertAll(settingsMap);
        }

        if (rawRoot.get("iqamaRules") instanceof List<?> rawRules) {
            for (Object obj : rawRules) {
                Map<String, Object> r = (Map<String, Object>) obj;
                String fixedStr = r.get("fixedTime") != null ? r.get("fixedTime").toString() : null;
                IqamaRule rule = new IqamaRule(
                        PrayerName.valueOf(r.get("prayerName").toString()),
                        IqamaMode.valueOf(r.get("mode").toString()),
                        ((Number) r.get("offsetMinutes")).intValue(),
                        fixedStr != null ? LocalTime.parse(fixedStr) : null,
                        Instant.now().toString()
                );
                iqamaRuleDao.upsert(rule);
            }
        }

        if (rawRoot.get("contents") instanceof List<?> rawContents) {
            contentItemDao.deleteAll();
            for (Object obj : rawContents) {
                Map<String, Object> c = (Map<String, Object>) obj;
                ContentItem item = new ContentItem(
                        0L,
                        ContentCategory.valueOf(c.get("category").toString()),
                        c.get("arabicText") != null ? c.get("arabicText").toString() : "",
                        c.get("translationFr") != null ? c.get("translationFr").toString() : null,
                        c.get("sourceRef").toString(),
                        Boolean.TRUE.equals(c.get("active")),
                        ((Number) c.get("displayOrder")).intValue(),
                        Instant.now().toString()
                );
                contentItemDao.insert(item);
            }
        }

        if (rawRoot.get("announcements") instanceof List<?> rawAnnouncements) {
            announcementDao.deleteAll();
            for (Object obj : rawAnnouncements) {
                Map<String, Object> a = (Map<String, Object>) obj;
                Announcement ann = new Announcement(
                        0L,
                        a.get("title").toString(),
                        a.get("body").toString(),
                        LocalDate.parse(a.get("startDate").toString()),
                        LocalDate.parse(a.get("endDate").toString()),
                        ((Number) a.get("priority")).intValue(),
                        Boolean.TRUE.equals(a.get("active")),
                        Instant.now().toString()
                );
                announcementDao.insert(ann);
            }
        }

        auditService.log(actor, "IMPORT_CONFIG", "config", "v" + num.intValue(), null, sourceFile.getFileName().toString());
    }
}
