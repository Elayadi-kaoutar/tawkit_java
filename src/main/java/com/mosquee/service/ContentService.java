package com.mosquee.service;

import com.mosquee.dao.AnnouncementDao;
import com.mosquee.dao.ContentItemDao;
import com.mosquee.model.Announcement;
import com.mosquee.model.ContentCategory;
import com.mosquee.model.ContentItem;
import com.mosquee.model.SchedulerSnapshot;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Gere la rotation des contenus du bandeau inferieur sans repetition immediate,
 * en priorisant les annonces actives et les contenus contextuels (apres priere, vendredi, jours blancs).
 */
public class ContentService {

    private final ContentItemDao contentItemDao;
    private final AnnouncementDao announcementDao;
    private final HijriService hijriService;
    private final AuditService auditService;

    private long lastContentId = -1L;
    private long lastAnnouncementId = -1L;
    private int tickStep = 0;

    public ContentService(
            ContentItemDao contentItemDao,
            AnnouncementDao announcementDao,
            HijriService hijriService,
            AuditService auditService
    ) {
        this.contentItemDao = contentItemDao;
        this.announcementDao = announcementDao;
        this.hijriService = hijriService;
        this.auditService = auditService;
    }

    /**
     * Represente l'element selectionne pour affichage dans le bandeau.
     */
    public record BannerDisplay(
            boolean announcement,
            String badge,
            String arabicText,
            String frenchText,
            String sourceOrDates
    ) {
    }

    /**
     * Selectionne le prochain element a afficher selon le contexte temporel et les annonces actives.
     */
    public synchronized BannerDisplay nextBannerItem(SchedulerSnapshot snapshot, int hijriAdjustmentDays) {
        LocalDate today = snapshot.currentTime().toLocalDate();
        List<Announcement> announcements = announcementDao.findActiveForDate(today);
        List<ContentItem> allActive = contentItemDao.findActive();

        // Les annonces actives passent en priorite (en alternant avec le contenu normal s'il y en a,
        // ou exclusivement 2 tours sur 3 pour garder une visibilite maximale).
        if (!announcements.isEmpty() && (allActive.isEmpty() || tickStep % 2 == 0)) {
            tickStep++;
            Announcement chosen = pickWithoutImmediateRepeat(announcements, lastAnnouncementId, Announcement::id);
            lastAnnouncementId = chosen.id();
            return new BannerDisplay(
                    true,
                    "ANNONCE — " + chosen.title(),
                    "",
                    chosen.body(),
                    "Du " + chosen.startDate() + " au " + chosen.endDate()
            );
        }

        tickStep++;
        if (allActive.isEmpty()) {
            return new BannerDisplay(
                    false,
                    "INFORMATION",
                    "",
                    "Aucun contenu actif configure. Ouvrez le panneau admin (Ctrl+Alt+A) pour en ajouter ou importer un fichier Tanzil.",
                    ""
            );
        }

        List<ContentItem> contextualPool = buildContextualPool(allActive, snapshot, today, hijriAdjustmentDays);
        ContentItem chosen = pickWithoutImmediateRepeat(contextualPool, lastContentId, ContentItem::id);
        lastContentId = chosen.id();

        return new BannerDisplay(
                false,
                chosen.category().getDisplayName(),
                chosen.arabicText(),
                chosen.translationFr() != null ? chosen.translationFr() : "",
                chosen.sourceRef()
        );
    }

    private List<ContentItem> buildContextualPool(
            List<ContentItem> allActive,
            SchedulerSnapshot snapshot,
            LocalDate today,
            int hijriAdjustmentDays
    ) {
        // 1. Apres la priere : priorite aux adhkar d'apres-priere.
        if (snapshot.postPrayerWindow()) {
            List<ContentItem> postPrayer = filterByCategory(allActive, ContentCategory.ADHKAR_APRES_PRIERE);
            if (!postPrayer.isEmpty()) {
                return postPrayer;
            }
        }

        // 2. Vendredi ou jours blancs : on inclut prioritairement les rappels dedies s'ils existent.
        List<ContentItem> contextual = new ArrayList<>();
        if (snapshot.friday()) {
            contextual.addAll(filterByCategory(allActive, ContentCategory.RAPPEL_VENDREDI));
        }
        if (hijriService.isWhiteDay(today, hijriAdjustmentDays)) {
            contextual.addAll(filterByCategory(allActive, ContentCategory.RAPPEL_JOURS_BLANCS));
        }

        if (!contextual.isEmpty() && tickStep % 3 == 1) {
            return contextual;
        }

        // Rotation generale : versets, invocations, hadiths (et rappels contextuels du jour).
        List<ContentItem> regular = new ArrayList<>();
        for (ContentItem item : allActive) {
            if (item.category() == ContentCategory.VERSET
                    || item.category() == ContentCategory.INVOCATION
                    || item.category() == ContentCategory.HADITH
                    || (snapshot.friday() && item.category() == ContentCategory.RAPPEL_VENDREDI)
                    || (hijriService.isWhiteDay(today, hijriAdjustmentDays)
                    && item.category() == ContentCategory.RAPPEL_JOURS_BLANCS)) {
                regular.add(item);
            }
        }
        return regular.isEmpty() ? allActive : regular;
    }

    private List<ContentItem> filterByCategory(List<ContentItem> items, ContentCategory category) {
        List<ContentItem> filtered = new ArrayList<>();
        for (ContentItem item : items) {
            if (item.category() == category) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    private <T> T pickWithoutImmediateRepeat(List<T> list, long lastId, java.util.function.ToLongFunction<T> idExtractor) {
        if (list.size() == 1) {
            return list.get(0);
        }
        for (T candidate : list) {
            if (idExtractor.applyAsLong(candidate) != lastId) {
                // Decalage cyclique simple pour parcourir tous les elements sans repetition immediate.
                int currentIdx = list.indexOf(candidate);
                int lastIdx = -1;
                for (int i = 0; i < list.size(); i++) {
                    if (idExtractor.applyAsLong(list.get(i)) == lastId) {
                        lastIdx = i;
                        break;
                    }
                }
                if (lastIdx >= 0) {
                    return list.get((lastIdx + 1) % list.size());
                }
                return list.get(currentIdx);
            }
        }
        return list.get(0);
    }

    /**
     * Importe des versets du Coran depuis un fichier officiel Tanzil au format "sourate|verset|texte_arabe".
     * Garantit que le texte coranique provient d'une source verifiee et n'est jamais saisi en dur.
     */
    public int importQuranFromTanzil(InputStream inputStream, String sourceLabel, int maxVersesToImport, String actor)
            throws IOException {
        int imported = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                String[] parts = trimmed.split("\\|", 3);
                if (parts.length < 3) {
                    continue;
                }
                String surah = parts[0].trim();
                String ayah = parts[1].trim();
                String arabicText = parts[2].trim();
                if (arabicText.isEmpty()) {
                    continue;
                }
                ContentItem item = new ContentItem(
                        0L,
                        ContentCategory.VERSET,
                        arabicText,
                        null,
                        "Coran " + surah + ":" + ayah + " (" + sourceLabel + ")",
                        true,
                        imported,
                        Instant.now().toString()
                );
                contentItemDao.insert(item);
                imported++;
                if (maxVersesToImport > 0 && imported >= maxVersesToImport) {
                    break;
                }
            }
        }
        if (imported > 0) {
            auditService.log(actor, "IMPORT_TANZIL", "content_item", null, null, imported + " versets importes");
        }
        return imported;
    }

    public List<ContentItem> findAllContent() {
        return contentItemDao.findAll();
    }

    public long addContent(ContentItem item, String actor) {
        validateContent(item);
        long id = contentItemDao.insert(item);
        auditService.log(actor, "CREATE_CONTENT", "content_item", Long.toString(id), null, item.sourceRef());
        return id;
    }

    public void updateContent(ContentItem item, String actor) {
        validateContent(item);
        contentItemDao.update(item);
        auditService.log(actor, "UPDATE_CONTENT", "content_item", Long.toString(item.id()), null, item.sourceRef());
    }

    public void deleteContent(long id, String actor) {
        contentItemDao.deleteById(id);
        auditService.log(actor, "DELETE_CONTENT", "content_item", Long.toString(id), null, null);
    }

    public List<Announcement> findAllAnnouncements() {
        return announcementDao.findAll();
    }

    public long addAnnouncement(Announcement announcement, String actor) {
        validateAnnouncement(announcement);
        long id = announcementDao.insert(announcement);
        auditService.log(actor, "CREATE_ANNOUNCEMENT", "announcement", Long.toString(id), null, announcement.title());
        return id;
    }

    public void updateAnnouncement(Announcement announcement, String actor) {
        validateAnnouncement(announcement);
        announcementDao.update(announcement);
        auditService.log(actor, "UPDATE_ANNOUNCEMENT", "announcement", Long.toString(announcement.id()), null, announcement.title());
    }

    public void deleteAnnouncement(long id, String actor) {
        announcementDao.deleteById(id);
        auditService.log(actor, "DELETE_ANNOUNCEMENT", "announcement", Long.toString(id), null, null);
    }

    private void validateContent(ContentItem item) {
        if (item.category() == null) {
            throw new IllegalArgumentException("La categorie de contenu est obligatoire.");
        }
        if ((item.arabicText() == null || item.arabicText().isBlank())
                && (item.translationFr() == null || item.translationFr().isBlank())) {
            throw new IllegalArgumentException("Le texte arabe ou francais doit etre renseigne.");
        }
        if (item.sourceRef() == null || item.sourceRef().isBlank()) {
            throw new IllegalArgumentException("La reference de source est obligatoire.");
        }
    }

    private void validateAnnouncement(Announcement announcement) {
        if (announcement.title() == null || announcement.title().isBlank()) {
            throw new IllegalArgumentException("Le titre de l'annonce est obligatoire.");
        }
        if (announcement.body() == null || announcement.body().isBlank()) {
            throw new IllegalArgumentException("Le texte de l'annonce est obligatoire.");
        }
        if (announcement.startDate() == null || announcement.endDate() == null) {
            throw new IllegalArgumentException("Les dates de debut et de fin sont obligatoires.");
        }
        if (announcement.endDate().isBefore(announcement.startDate())) {
            throw new IllegalArgumentException("La date de fin doit etre superieure ou egale a la date de debut.");
        }
    }
}
