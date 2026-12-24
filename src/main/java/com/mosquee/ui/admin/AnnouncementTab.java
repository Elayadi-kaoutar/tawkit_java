package com.mosquee.ui.admin;

import static com.mosquee.ui.admin.Forms.defaultGbc;
import static com.mosquee.ui.admin.Forms.addRow;

import com.mosquee.model.Announcement;
import com.mosquee.service.ContentService;
import com.mosquee.service.I18nService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/** Onglet des annonces. */
public final class AnnouncementTab extends JPanel {

    private final I18nService i18n;
    private final String actor;
    private final ContentService contentService;
    private final Runnable onAudit;
    private final Runnable onChanged;
    private DefaultTableModel announcementTableModel;
    private List<Announcement> loadedAnnouncements;

    public AnnouncementTab(I18nService i18n, String actor, ContentService contentService, Runnable onAudit, Runnable onChanged) {
        super(new BorderLayout(8, 8));
        this.i18n = i18n;
        this.actor = actor;
        this.contentService = contentService;
        this.onAudit = onAudit;
        this.onChanged = onChanged;
        build();
    }

    private void build() {
        JPanel panel = this;
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        announcementTableModel = new DefaultTableModel(
                new Object[] { "ID", i18n.t("admin.col.title"), i18n.t("admin.col.start"), i18n.t("admin.col.end"), i18n.t("admin.col.priority"), i18n.t("admin.col.active") }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(announcementTableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        refresh();

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addBtn = new JButton(i18n.t("admin.ann.new"));
        JButton editBtn = new JButton(i18n.t("btn.edit"));
        JButton deleteBtn = new JButton(i18n.t("btn.delete"));

        addBtn.addActionListener(e -> openAnnouncementEditor(null));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                openAnnouncementEditor(loadedAnnouncements.get(row));
            }
        });
        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                Announcement ann = loadedAnnouncements.get(row);
                contentService.deleteAnnouncement(ann.id(), actor);
                refresh();
                onAudit.run();
                onChanged.run();
            }
        });

        toolbar.add(addBtn);
        toolbar.add(editBtn);
        toolbar.add(deleteBtn);

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
    }
    private void openAnnouncementEditor(Announcement existing) {
        JTextField titleField = new JTextField(25);
        JTextArea bodyArea = new JTextArea(4, 25);
        JTextField startField = new JTextField(LocalDate.now().toString(), 12);
        JTextField endField = new JTextField(LocalDate.now().plusDays(7).toString(), 12);
        JSpinner prioritySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
        JCheckBox activeBox = new JCheckBox(i18n.t("admin.ann.active"), true);

        if (existing != null) {
            titleField.setText(existing.title());
            bodyArea.setText(existing.body());
            startField.setText(existing.startDate().toString());
            endField.setText(existing.endDate().toString());
            prioritySpinner.setValue(existing.priority());
            activeBox.setSelected(existing.active());
        }

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = defaultGbc();
        int r = 0;
        addRow(form, g, r++, i18n.t("admin.ann.title"), titleField);
        addRow(form, g, r++, i18n.t("admin.ann.body"), new JScrollPane(bodyArea));
        addRow(form, g, r++, i18n.t("admin.ann.start"), startField);
        addRow(form, g, r++, i18n.t("admin.ann.end"), endField);
        addRow(form, g, r++, i18n.t("admin.ann.priority"), prioritySpinner);
        addRow(form, g, r, i18n.t("admin.status"), activeBox);

        int res = JOptionPane.showConfirmDialog(this, form,
                existing == null ? i18n.t("admin.ann.new") : i18n.t("admin.ann.edit"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                Announcement ann = new Announcement(
                        existing != null ? existing.id() : 0L,
                        titleField.getText().trim(),
                        bodyArea.getText().trim(),
                        LocalDate.parse(startField.getText().trim()),
                        LocalDate.parse(endField.getText().trim()),
                        (Integer) prioritySpinner.getValue(),
                        activeBox.isSelected(),
                        existing != null ? existing.createdAt() : null);
                if (existing == null) {
                    contentService.addAnnouncement(ann, actor);
                } else {
                    contentService.updateAnnouncement(ann, actor);
                }
                refresh();
                onAudit.run();
                onChanged.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), i18n.t("admin.validation"), JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    public void refresh() {
        announcementTableModel.setRowCount(0);
        loadedAnnouncements = contentService.findAllAnnouncements();
        for (Announcement ann : loadedAnnouncements) {
            announcementTableModel.addRow(new Object[] {
                    ann.id(),
                    ann.title(),
                    ann.startDate(),
                    ann.endDate(),
                    ann.priority(),
                    ann.active() ? i18n.t("admin.yes") : i18n.t("admin.no")
            });
        }
    }
}
