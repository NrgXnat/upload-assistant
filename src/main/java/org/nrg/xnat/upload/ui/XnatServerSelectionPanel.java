/*
 * upload-assistant: org.nrg.xnat.upload.ui.XnatServerSelectionPanel
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *  
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.nrg.framework.ui.TraceableGridBagPanel;
import org.nrg.xnat.upload.application.UploadAssistantSettings;
import org.nrg.xnat.upload.net.XnatServer;
import org.nrg.xnat.upload.util.Messages;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Vector;

import static org.nrg.xnat.upload.application.UploadAssistant.getSettings;

public final class XnatServerSelectionPanel extends TraceableGridBagPanel implements ActionListener {
    public XnatServerSelectionPanel(final XnatServerAuthenticationPage parent, final boolean trace) {
        super(trace);

        _parent = parent;
        setLayout(null);

        final String defaultServer = getSettings().getDefaultXnatServer();
        final Vector<Vector<Object>> data = new Vector<>();
        for (final XnatServer server : getSettings().getXnatServers()) {
            data.add(new Vector<Object>(Arrays.asList(server.getAddress(),
                                                      server.getUsername(),
                                                      server.isAllowUnverifiedHttps(),
                                                      StringUtils.equals(defaultServer, server.getName()))));
        }

        final DefaultTableModel model = new DefaultTableModel(data, TABLE_HEADERS) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return true;
            }

            public void setValueAt(final Object value, final int row, final int column) {
                data.get(row).set(column, value);
                fireTableCellUpdated(row, column);
                if (column == 3 && ((boolean) value)) {
                    for (int index = 0; index < data.size(); index++) {
                        if (index == row) {
                            continue;
                        }
                        if ((boolean) data.get(index).get(column)) {
                            data.get(index).set(column, false);
                            fireTableCellUpdated(index, column);
                        }
                    }
                }
            }
        };

        final RowSorter<TableModel> sorter = new TableRowSorter<TableModel>(model) {{
            setSortKeys(Arrays.asList(new RowSorter.SortKey(0, SortOrder.ASCENDING), new RowSorter.SortKey(1, SortOrder.ASCENDING)));
            setComparator(0, EMPTY_STRING_LAST);
            setComparator(1, EMPTY_STRING_LAST);
        }};

        final JTable table = new JTable(model) {
            @Override
            public Class getColumnClass(int column) {
                switch (column) {
                    case 2:
                    case 3:
                        return Boolean.class;
                    default:
                        return String.class;
                }
            }
        };

        table.setRowSorter(sorter);
        table.setBackground(Color.LIGHT_GRAY);
        table.setForeground(Color.black);
        table.setRowHeight(30);
        table.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(final KeyEvent e) {
                super.keyReleased(e);
            }
        });

        // create JScrollPane
        final JScrollPane pane = new JScrollPane(table) {{
            setBounds(0, 0, 880, 200);
        }};

        final JButton create = new JButton(new ImageIcon(getClass().getResource("/images/file-added-16.png"))) {{
            setToolTipText(Messages.getMessage("xnatserverauthenticationpanel.controls.create"));
            addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(final ActionEvent e) {
                    _parent.showConfigurationPanel();
                }
            });
        }};

        final JButton delete = new JButton(new ImageIcon(getClass().getResource("/images/file-delete-16.png"))) {{
            setToolTipText(Messages.getMessage("xnatserverauthenticationpanel.controls.delete"));
            addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(final ActionEvent event) {
                    final String toBeDeleted = _settings.getCurrentXnatServer().getName();
                    _settings.deleteServer(toBeDeleted);
                    adjustPanelState();
                    _parent.validateContents(getParent(), event);
                }
            });
        }};

        final JPanel buttons = new JPanel(new FlowLayout()) {{
            add(create);
            add(delete);
        }};

        create.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(final ActionEvent event) {
                // add empty row to the model
                model.addRow(new Object[] {"", "", false, false});
                sorter.allRowsChanged();
                table.editCellAt(model.getRowCount() - 1, 0);
                table.setSurrendersFocusOnKeystroke(true);
                table.getEditorComponent().requestFocus();
            }
        });

        // button remove row
        btnDelete.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(final ActionEvent event) {
                int i = table.getSelectedRow();
                if (i >= 0) {
                    model.removeRow(i);
                }
            }
        });

        add(pane);
        add(btnAdd);
        add(btnDelete);

        setVisible(true);
    }

    @Override
    public void actionPerformed(final ActionEvent e) {

    }

    private static final Comparator<String> EMPTY_STRING_LAST = new Comparator<String>() {
        @Override
        public int compare(final String first, final String second) {
            // If they're both blank, it's the same.
            if (!StringUtils.isNoneBlank(first, second)) {
                return 0;
            }
            if (StringUtils.isBlank(first)) {
                return 1;
            }
            if (StringUtils.isBlank(second)) {
                return -1;
            }
            return StringUtils.compare(first, second);
        }
    };

    private static final Vector<String> TABLE_HEADERS = new Vector<>(Arrays.asList(Messages.getMessage("xnatserverselectionpanel.table.header.address"),
                                                                                   Messages.getMessage("xnatserverselectionpanel.table.header.username"),
                                                                                   Messages.getMessage("xnatserverselectionpanel.table.header.unverified"),
                                                                                   Messages.getMessage("xnatserverselectionpanel.table.header.default")));

    private final XnatServerAuthenticationPage _parent;
}
