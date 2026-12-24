package com.mosquee.service;

import com.mosquee.dao.IqamaRuleDao;
import com.mosquee.model.IqamaMode;
import com.mosquee.model.IqamaRule;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerTimes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;

/**
 * Calcule les horaires d'iqama et verifie leur coherence par rapport aux adhans.
 */
public class IqamaService {

    private final IqamaRuleDao iqamaRuleDao;
    private final AuditService auditService;

    public IqamaService(IqamaRuleDao iqamaRuleDao, AuditService auditService) {
        this.iqamaRuleDao = iqamaRuleDao;
        this.auditService = auditService;
    }

    public Map<PrayerName, IqamaRule> loadAllRules() {
        return iqamaRuleDao.findAll();
    }

    /**
     * Calcule l'horaire d'iqama pour les 5 prieres obligatoires d'une journee.
     * Le vendredi, la regle speciale JUMUAH remplace la regle DHUHR.
     */
    public Map<PrayerName, LocalTime> computeIqamaTimes(PrayerTimes prayers, Map<PrayerName, IqamaRule> rules) {
        return computeIqamaTimes(prayers, rules, false);
    }

    public Map<PrayerName, LocalTime> computeIqamaTimes(
            PrayerTimes prayers, Map<PrayerName, IqamaRule> rules, boolean roundTo5Minutes) {
        Map<PrayerName, LocalTime> result = new EnumMap<>(PrayerName.class);
        boolean isFriday = prayers.date().getDayOfWeek() == DayOfWeek.FRIDAY;

        for (PrayerName prayer : new PrayerName[]{
                PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA}) {
            PrayerName ruleKey = (prayer == PrayerName.DHUHR && isFriday && rules.containsKey(PrayerName.JUMUAH))
                    ? PrayerName.JUMUAH
                    : prayer;
            IqamaRule rule = rules.get(ruleKey);
            if (rule != null) {
                LocalTime iqama = computeSingleIqama(prayers.getTime(prayer), rule);
                if (roundTo5Minutes && rule.mode() == IqamaMode.OFFSET) {
                    iqama = roundUpTo5Minutes(iqama);
                }
                result.put(prayer, iqama);
            }
        }
        return result;
    }

    /**
     * Arrondit un horaire aux 5 minutes superieures (ex: 13:22 -> 13:25).
     */
    public LocalTime roundUpTo5Minutes(LocalTime time) {
        int mod = time.getMinute() % 5;
        return mod == 0 ? time : time.plusMinutes(5 - mod);
    }

    /**
     * Calcule l'heure d'iqama d'une priere donnee selon sa regle (OFFSET ou FIXED).
     */
    public LocalTime computeSingleIqama(LocalTime adhanTime, IqamaRule rule) {
        if (rule.mode() == IqamaMode.OFFSET) {
            return adhanTime.plusMinutes(rule.offsetMinutes());
        }
        if (rule.fixedTime() == null) {
            throw new IllegalArgumentException("Une heure fixe doit etre renseignee pour le mode FIXED.");
        }
        return rule.fixedTime();
    }

    /**
     * Valide qu'une regle produit un iqama strictement apres l'adhan et avant la priere suivante.
     */
    public void validateRule(IqamaRule rule, PrayerTimes referencePrayers) {
        if (rule.mode() == IqamaMode.OFFSET) {
            if (rule.offsetMinutes() < 1 || rule.offsetMinutes() > 180) {
                throw new IllegalArgumentException("Le delai d'iqama doit etre compris entre 1 et 180 minutes.");
            }
        } else if (rule.fixedTime() == null) {
            throw new IllegalArgumentException("L'heure fixe d'iqama est obligatoire.");
        }

        LocalTime adhan = referencePrayers.getTime(rule.prayerName());
        LocalTime iqama = computeSingleIqama(adhan, rule);

        if (!iqama.isAfter(adhan)) {
            throw new IllegalArgumentException(
                    "L'iqama de " + rule.prayerName().getLabelFr() + " (" + iqama
                            + ") doit etre strictement apres l'adhan (" + adhan + ").");
        }

        LocalTime nextBoundary = nextPrayerBoundary(rule.prayerName(), referencePrayers);
        if (nextBoundary != null && !iqama.isBefore(nextBoundary)) {
            throw new IllegalArgumentException(
                    "L'iqama de " + rule.prayerName().getLabelFr() + " (" + iqama
                            + ") doit etre avant la priere suivante (" + nextBoundary + ").");
        }
    }

    /**
     * Valide puis sauvegarde une regle d'iqama et trace le changement dans l'audit.
     */
    public void saveRule(IqamaRule rule, PrayerTimes referencePrayers, String actor) {
        validateRule(rule, referencePrayers);
        IqamaRule previous = iqamaRuleDao.findByPrayer(rule.prayerName()).orElse(null);
        iqamaRuleDao.upsert(rule);
        auditService.log(
                actor,
                "UPDATE_IQAMA_RULE",
                "iqama_rule",
                rule.prayerName().name(),
                previous != null ? describeRule(previous) : null,
                describeRule(rule)
        );
    }

    private LocalTime nextPrayerBoundary(PrayerName prayer, PrayerTimes prayers) {
        return switch (prayer) {
            case FAJR -> prayers.chourouq();
            case DHUHR, JUMUAH -> prayers.asr();
            case ASR -> prayers.maghrib();
            case MAGHRIB -> prayers.isha();
            case ISHA, CHOUROUQ -> null;
        };
    }

    private String describeRule(IqamaRule rule) {
        return rule.mode() == IqamaMode.OFFSET
                ? "OFFSET +" + rule.offsetMinutes() + " min"
                : "FIXED " + rule.fixedTime();
    }

    /**
     * Indique si une date correspond au vendredi (jour de Jumu'ah).
     */
    public boolean isFriday(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.FRIDAY;
    }
}
