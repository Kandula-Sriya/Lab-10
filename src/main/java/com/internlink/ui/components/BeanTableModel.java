package com.internlink.ui.components;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Read-only table model backed by a list of objects. */
public class BeanTableModel<T> extends AbstractTableModel {

    private final List<Column<T>> columns;
    private List<T> rows = new ArrayList<>();

    public BeanTableModel(List<Column<T>> columns) {
        this.columns = columns;
    }

    public void setRows(List<T> rows) {
        this.rows = new ArrayList<>(rows);
        fireTableDataChanged();
    }

    public T rowAt(int modelIndex) {
        return rows.get(modelIndex);
    }

    public List<T> rows() {
        return rows;
    }

    public List<Column<T>> columns() {
        return columns;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).header();
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return columns.get(column).type();
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        return columns.get(columnIndex).getter().apply(rows.get(rowIndex));
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }
}
