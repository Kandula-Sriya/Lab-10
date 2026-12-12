package com.internlink.ui.components;

import com.internlink.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.table.TableRowSorter;
import java.awt.CardLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** A styled, sortable, searchable table with an empty-state message. */
public class DataTable<T> extends JPanel {

    private final BeanTableModel<T> model;
    private final JTable table;
    private final TableRowSorter<BeanTableModel<T>> sorter;
    private final CardLayout cards = new CardLayout();
    private final JLabel emptyLabel;
    private RowFilter<BeanTableModel<T>, Integer> extraFilter;
    private String searchText = "";

    public DataTable(List<Column<T>> columns, String emptyMessage) {
        setLayout(cards);
        setOpaque(false);
        model = new BeanTableModel<>(columns);
        table = new JTable(model) {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                // fill the width when there is room, otherwise keep column widths and scroll sideways
                return getParent() == null || getPreferredSize().width < getParent().getWidth();
            }
        };
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(Theme.font(java.awt.Font.BOLD, 12f));
        table.setDefaultRenderer(Object.class, new CellRenderer());
        table.setDefaultRenderer(Number.class, new CellRenderer());
        table.setDefaultRenderer(Integer.class, new CellRenderer());
        table.setDefaultRenderer(Long.class, new CellRenderer());
        table.setDefaultRenderer(java.math.BigDecimal.class, new CellRenderer());
        table.setDefaultRenderer(java.time.LocalDateTime.class, new CellRenderer());
        table.setDefaultRenderer(java.time.LocalDate.class, new CellRenderer());
        for (int i = 0; i < columns.size(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(columns.get(i).width());
        }
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(java.awt.Color.WHITE);

        emptyLabel = new JLabel(emptyMessage, SwingConstants.CENTER);
        emptyLabel.setForeground(Theme.MUTED);
        emptyLabel.setFont(Theme.font(java.awt.Font.PLAIN, 14f));
        emptyLabel.setOpaque(true);
        emptyLabel.setBackground(java.awt.Color.WHITE);
        emptyLabel.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        add(scroll, "table");
        add(emptyLabel, "empty");
        cards.show(this, "empty");
    }

    public void setRows(List<T> rows) {
        T previous = selected().orElse(null);
        model.setRows(rows);
        updateEmptyState();
        if (previous != null) {
            int idx = model.rows().indexOf(previous);
            if (idx >= 0) {
                int view = table.convertRowIndexToView(idx);
                if (view >= 0) {
                    table.getSelectionModel().setSelectionInterval(view, view);
                }
            }
        }
    }

    public Optional<T> selected() {
        int view = table.getSelectedRow();
        if (view < 0) {
            return Optional.empty();
        }
        int modelIndex = table.convertRowIndexToModel(view);
        return modelIndex >= 0 && modelIndex < model.getRowCount() ? Optional.of(model.rowAt(modelIndex)) : Optional.empty();
    }

    public void onSelectionChange(Runnable listener) {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                listener.run();
            }
        });
    }

    public void onDoubleClick(Consumer<T> handler) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) {
                    selected().ifPresent(handler);
                }
            }
        });
    }

    /** Case-insensitive text search across all columns. */
    public void search(String text) {
        searchText = text == null ? "" : text.trim();
        applyFilters();
    }

    /** An additional filter, for example by status or type. Pass null to clear it. */
    public void setExtraFilter(RowFilter<BeanTableModel<T>, Integer> filter) {
        extraFilter = filter;
        applyFilters();
    }

    private void applyFilters() {
        java.util.List<RowFilter<BeanTableModel<T>, Integer>> filters = new java.util.ArrayList<>();
        if (!searchText.isEmpty()) {
            filters.add(new RowFilter<>() {
                private final Pattern p = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);

                @Override
                public boolean include(Entry<? extends BeanTableModel<T>, ? extends Integer> entry) {
                    for (int i = 0; i < entry.getValueCount(); i++) {
                        if (p.matcher(com.internlink.ui.Formats.of(entry.getValue(i))).find()) {
                            return true;
                        }
                    }
                    return false;
                }
            });
        }
        if (extraFilter != null) {
            filters.add(extraFilter);
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        updateEmptyState();
    }

    private void updateEmptyState() {
        cards.show(this, table.getRowCount() == 0 ? "empty" : "table");
    }

    public JTable table() {
        return table;
    }

    public int visibleRowCount() {
        return table.getRowCount();
    }
}
