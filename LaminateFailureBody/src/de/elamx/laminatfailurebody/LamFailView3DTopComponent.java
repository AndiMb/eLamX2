/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
 * 
 *  This file is part of eLamX².
 *
 *  eLamX² is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  eLamX² is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with eLamX².  If not, see <http://www.gnu.org/licenses/>.
 */
package de.elamx.laminatfailurebody;

import de.elamx.clt.CLTRefreshListener;
import de.elamx.clt.CLT_Laminate;
import de.elamx.core.NotesLabel;
import de.view3d.scene.Mesh;
import de.elamx.core.Calculation;
import de.elamx.core.ELamXDecimalFormat;
import de.elamx.core.GlobalProperties;
import de.elamx.core.RawDataExportService;
import de.elamx.core.SnapshotService;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.eLamXLookup;
import de.elamx.utilities.AutoRowHeightTable;
import de.view3d.View3D;
import de.view3d.View3DProperties;
import java.awt.Color;
import java.awt.EventQueue;
import java.awt.font.TextAttribute;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.File;
import java.io.Writer;
import java.io.IOException;
import java.text.AttributedString;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.util.Exceptions;
import org.openide.util.NbBundle;
import org.openide.util.lookup.Lookups;
import org.openide.windows.TopComponent;

@TopComponent.Description(
        preferredID = "LamFailView3DTopComponent",
        iconBase="de/elamx/laminatfailurebody/resources/laminatversagenskoerper.png"
)
public final class LamFailView3DTopComponent extends TopComponent implements PropertyChangeListener {

    public final static Set<Laminat> uniqueLaminates = new HashSet<Laminat>();
    private final Laminat laminate;
    private final AttributedString captionX = new AttributedString("nx");
    private final AttributedString captionY = new AttributedString("ny");
    private final AttributedString captionZ = new AttributedString("nxy");
    private final LaminateTableModel model = new LaminateTableModel();
    private boolean showMessages = true;
    private final ELamXDecimalFormat forceFormat = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_FORCE);

    private final NotesLabel notes = new NotesLabel(700);
    private final CLT_Laminate cltLaminate;
    private final CLTRefreshListener notesUpdate = this::showNotes;

    public LamFailView3DTopComponent(Laminat laminate) {
        this.laminate = laminate;
        this.laminate.addPropertyChangeListener(this);
        captionX.addAttribute(TextAttribute.SUPERSCRIPT, TextAttribute.SUPERSCRIPT_SUB, 1, 2);
        captionY.addAttribute(TextAttribute.SUPERSCRIPT, TextAttribute.SUPERSCRIPT_SUB, 1, 2);
        captionZ.addAttribute(TextAttribute.SUPERSCRIPT, TextAttribute.SUPERSCRIPT_SUB, 1, 3);
        initComponents();
        setName(NbBundle.getMessage(LamFailView3DTopComponent.class, "CTL_CLT_LamFailView3DTopComponent", laminate.getName()));
        setToolTipText(NbBundle.getMessage(LamFailView3DTopComponent.class, "HINT_CLT_LamFailView3DTopComponent"));
        View3DProperties.getDefault().addPropertyChangeListener(this);
        associateLookup(Lookups.fixed(laminate, new Snapshot(), new VTKExport()));
        eLamXLookup.getDefault().addPropertyChangeListener(this);
        nxpResultLabel.setText(forceFormat.format(0.0));
        nxmResultLabel.setText(forceFormat.format(0.0));
        nypResultLabel.setText(forceFormat.format(0.0));
        nymResultLabel.setText(forceFormat.format(0.0));
        nxypResultLabel.setText(forceFormat.format(0.0));
        nxymResultLabel.setText(forceFormat.format(0.0));
        add(notes, java.awt.BorderLayout.PAGE_START);
        firstPlyRButton.addItemListener(evt -> showNotes());
        CLT_Laminate existing = laminate.getLookup().lookup(CLT_Laminate.class);
        cltLaminate = existing != null ? existing : new CLT_Laminate(laminate);
        cltLaminate.addCLTRefreshListener(notesUpdate);
        showNotes();
    }

    /** Zwischenfaserbruch rechnet mit den Lastniveaus, Faserbruch ohne sie. */
    private void showNotes() {
        notes.show(!firstPlyRButton.isSelected() && laminate.getLayers().stream().anyMatch(Layer::hasLoadLevel)
                ? List.of(NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.loadLevel")) : List.of());
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        buttonGroup1 = new javax.swing.ButtonGroup();
        controlPanel = new javax.swing.JPanel();
        inputPanel = new javax.swing.JPanel();
        firstPlyRButton = new javax.swing.JRadioButton();
        lastPlyRButton = new javax.swing.JRadioButton();
        drawButton = new javax.swing.JButton();
        resultPanel = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new AutoRowHeightTable();
        jTable1.setDefaultRenderer(Color.class, new ColorRenderer(true));
        jPanel1 = new javax.swing.JPanel();
        nxpLabel = new javax.swing.JLabel();
        nxpResultLabel = new javax.swing.JLabel();
        nxmLabel = new javax.swing.JLabel();
        nxmResultLabel = new javax.swing.JLabel();
        nymLabel = new javax.swing.JLabel();
        nypResultLabel = new javax.swing.JLabel();
        nypLabel = new javax.swing.JLabel();
        nymResultLabel = new javax.swing.JLabel();
        nxypLabel = new javax.swing.JLabel();
        nxypResultLabel = new javax.swing.JLabel();
        nxymLabel = new javax.swing.JLabel();
        nxymResultLabel = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        view3D = new View3D(captionX, captionY, captionZ, true);

        setLayout(new java.awt.BorderLayout());

        controlPanel.setPreferredSize(new java.awt.Dimension(250, 620));

        inputPanel.setBorder(javax.swing.BorderFactory.createTitledBorder(org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "InputPanel.Titel"))); // NOI18N

        buttonGroup1.add(firstPlyRButton);
        firstPlyRButton.setSelected(true);
        org.openide.awt.Mnemonics.setLocalizedText(firstPlyRButton, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.firstPlyRButton.text")); // NOI18N

        buttonGroup1.add(lastPlyRButton);
        org.openide.awt.Mnemonics.setLocalizedText(lastPlyRButton, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.lastPlyRButton.text")); // NOI18N

        javax.swing.GroupLayout inputPanelLayout = new javax.swing.GroupLayout(inputPanel);
        inputPanel.setLayout(inputPanelLayout);
        inputPanelLayout.setHorizontalGroup(
            inputPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, inputPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(inputPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(lastPlyRButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(firstPlyRButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        inputPanelLayout.setVerticalGroup(
            inputPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(inputPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(firstPlyRButton)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lastPlyRButton)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        org.openide.awt.Mnemonics.setLocalizedText(drawButton, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.drawButton.text")); // NOI18N
        drawButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                drawButtonActionPerformed(evt);
            }
        });

        resultPanel.setBorder(javax.swing.BorderFactory.createTitledBorder(org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "ResultPanel.legend.caption"))); // NOI18N

        jScrollPane1.setPreferredSize(new java.awt.Dimension(200, 275));

        jTable1.setModel(model);
        jScrollPane1.setViewportView(jTable1);

        javax.swing.GroupLayout resultPanelLayout = new javax.swing.GroupLayout(resultPanel);
        resultPanel.setLayout(resultPanelLayout);
        resultPanelLayout.setHorizontalGroup(
            resultPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 0, Short.MAX_VALUE)
            .addGroup(resultPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(resultPanelLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 284, Short.MAX_VALUE)
                    .addContainerGap()))
        );
        resultPanelLayout.setVerticalGroup(
            resultPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 207, Short.MAX_VALUE)
            .addGroup(resultPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(resultPanelLayout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 240, Short.MAX_VALUE)
                    .addContainerGap()))
        );

        jPanel1.setBorder(javax.swing.BorderFactory.createTitledBorder(org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "ResultPanel.intersection.caption"))); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nxpLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nxpLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nxpResultLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nxpResultLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nxmLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nxmLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nxmResultLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nxmResultLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nymLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nymLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nypResultLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nypResultLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nypLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nypLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nymResultLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nymResultLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nxypLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nxypLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nxypResultLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nxypResultLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nxymLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nxymLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(nxymResultLabel, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.nxymResultLabel.text")); // NOI18N

        org.openide.awt.Mnemonics.setLocalizedText(jLabel1, org.openide.util.NbBundle.getMessage(LamFailView3DTopComponent.class, "LamFailView3DTopComponent.jLabel1.text")); // NOI18N

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(nypLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(nxypLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(nxpLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(14, 14, 14)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(nypResultLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 50, Short.MAX_VALUE)
                            .addComponent(nxpResultLabel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(nxypResultLabel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(18, 18, 18)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(nxmLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(nymLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(nxymLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(nymResultLabel, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, 51, Short.MAX_VALUE)
                            .addComponent(nxymResultLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(nxmResultLabel, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                    .addComponent(jLabel1, javax.swing.GroupLayout.Alignment.TRAILING))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(nxpLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(nxpResultLabel)
                    .addComponent(nxmLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(nxmResultLabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(nymLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(nypResultLabel)
                    .addComponent(nypLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(nymResultLabel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(nxypLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(nxypResultLabel)
                    .addComponent(nxymLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(nxymResultLabel))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout controlPanelLayout = new javax.swing.GroupLayout(controlPanel);
        controlPanel.setLayout(controlPanelLayout);
        controlPanelLayout.setHorizontalGroup(
            controlPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(inputPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(drawButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(resultPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        controlPanelLayout.setVerticalGroup(
            controlPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, controlPanelLayout.createSequentialGroup()
                .addComponent(inputPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(drawButton)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(resultPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        add(controlPanel, java.awt.BorderLayout.LINE_END);
        add(view3D, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void drawButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_drawButtonActionPerformed
        updateView();
    }//GEN-LAST:event_drawButtonActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.ButtonGroup buttonGroup1;
    private javax.swing.JPanel controlPanel;
    private javax.swing.JButton drawButton;
    private javax.swing.JRadioButton firstPlyRButton;
    private javax.swing.JPanel inputPanel;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable jTable1;
    private javax.swing.JRadioButton lastPlyRButton;
    private javax.swing.JLabel nxmLabel;
    private javax.swing.JLabel nxmResultLabel;
    private javax.swing.JLabel nxpLabel;
    private javax.swing.JLabel nxpResultLabel;
    private javax.swing.JLabel nxymLabel;
    private javax.swing.JLabel nxymResultLabel;
    private javax.swing.JLabel nxypLabel;
    private javax.swing.JLabel nxypResultLabel;
    private javax.swing.JLabel nymLabel;
    private javax.swing.JLabel nymResultLabel;
    private javax.swing.JLabel nypLabel;
    private javax.swing.JLabel nypResultLabel;
    private javax.swing.JPanel resultPanel;
    private de.view3d.View3D view3D;
    // End of variables declaration//GEN-END:variables

    @Override
    public void componentClosed() {
        if (calculation != null) {
            calculation.cancel();
        }
        eLamXLookup.getDefault().removePropertyChangeListener(this);
        laminate.removePropertyChangeListener(this);
        cltLaminate.removeCLTRefreshListener(notesUpdate);
        View3DProperties.getDefault().removePropertyChangeListener(this);
        uniqueLaminates.remove(laminate);
    }

    @Override
    public int getPersistenceType() {
        return TopComponent.PERSISTENCE_NEVER;
    }

    void writeProperties(java.util.Properties p) {
        // better to version settings since initial version as advocated at
        // http://wiki.apidesign.org/wiki/PropertyFiles
        p.setProperty("version", "1.0");
        // TODO store your settings
    }

    void readProperties(java.util.Properties p) {
        String version = p.getProperty("version");
        // TODO read your settings according to their version
    }

    private List<Mesh> shapes;
    private double scalFac = -1.0;
    private Calculation calculation;

    private void updateView() {
        if (!checkLaminate()) {
            return;
        }
        if (calculation != null) {
            calculation.cancel();
        }
        drawButton.setEnabled(false);
        ArrayList<Color> layerColor = new ArrayList<>();
        double layerNum = laminate.getNumberofLayers();
        for (int ii = 0; ii < layerNum; ii++) {
            layerColor.add(getRainbowColor(ii / layerNum));
        }
        int numOfElements = (int) (View3DProperties.getDefault().getNetQuality() * 200);
        PlyFailureCriterion pfc = new PlyFailureCriterion(laminate,
                layerColor,
                firstPlyRButton.isSelected() ? PlyFailureCriterion.FIRST_PLY_FAILURE : PlyFailureCriterion.FINAL_FAILURE,
                numOfElements);
        calculation = Calculation.start(NbBundle.getMessage(LamFailView3DTopComponent.class, "Task.drawFailureBody"),
                pfc::getCriterion,
                result -> showResult(result, layerColor),
                () -> {
                    calculation = null;
                    drawButton.setEnabled(true);
                });
    }

    private void showResult(PlyFailureCriterion.FailureSurfaceResult result, ArrayList<Color> layerColor) {
        Mesh shape = result.getFailureBody();
        if (shape != null) {
            shapes = new ArrayList<>(1);
            shapes.add(shape);
            scalFac = result.getScaleFactor();
        } else {
            shapes = null;
            scalFac = -1.0;
        }
        view3D.setShape3D(shapes, 1.0/scalFac);
        model.setLaminate(laminate, layerColor);
        nxpResultLabel.setText(forceFormat.format(result.axisIntersections[0]));
        nxmResultLabel.setText(forceFormat.format(result.axisIntersections[1]));
        nypResultLabel.setText(forceFormat.format(result.axisIntersections[2]));
        nymResultLabel.setText(forceFormat.format(result.axisIntersections[3]));
        nxypResultLabel.setText(forceFormat.format(result.axisIntersections[4]));
        nxymResultLabel.setText(forceFormat.format(result.axisIntersections[5]));
    }

    private boolean checkLaminate() {
        if (laminate.getNumberofLayers() == 0){
            DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(NbBundle.getMessage(LamFailView3DTopComponent.class, "Warning.nolaminate"), NotifyDescriptor.WARNING_MESSAGE));
            return false;
        }
        for (Layer l : laminate.getLayers()) {
            Material m = l.getMaterial();
            String error = l.getCriterionError();
            if (error != null) {
                if (showMessages) {
                    DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(NbBundle.getMessage(LamFailView3DTopComponent.class, "Warning.incompleteMaterial", m.getName(), error), NotifyDescriptor.ERROR_MESSAGE));
                }
                return false;
            }
        }
        String error = cltLaminate.getInputError();
        if (error != null) {
            if (showMessages) {
                DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(error, NotifyDescriptor.ERROR_MESSAGE));
            }
            return false;
        }
        return true;
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getPropertyName().equals(Laminat.PROP_NAME)) {
            setName(NbBundle.getMessage(LamFailView3DTopComponent.class, "CTL_CLT_LamFailView3DTopComponent", laminate.getName()));
        } else if (evt.getPropertyName().equals(View3DProperties.PROP_NETQUALITY)) {
            showMessages = false;
            updateView();
            showMessages = true;
        } else if (evt.getPropertyName().equals(eLamXLookup.PROP_FILEOBJECT)){
            EventQueue.invokeLater(new Runnable() {
                @Override
                public void run() {
                    LamFailView3DTopComponent.this.close();
                }
            });
        }
    }

    private Color getRainbowColor(double value) {
        int r = 0;
        int g = 255;
        int b = 0;

        if (value < 0.25) {
            r = 255;
        } else if (value <= 0.5 && value >= 0.25) {
            r = (int) (255.0 - 255.0 * (value - 0.25) / 0.25);
        }

        if (value <= 0.25) {
            g = (int) (255.0 * value / 0.25);
        } else if (value >= 0.75) {
            g = (int) (255.0 - 255.0 * (value - 0.75) / 0.25);
        }

        if (value > 0.75) {
            b = 255;
        } else if (value >= 0.5 && value <= 0.75) {
            b = (int) (255.0 * (value - 0.5) / 0.25);
        }

        return new Color(r, g, b);
    }


    private class Snapshot implements SnapshotService {

        @Override
        public void saveSnapshot(File file) {
            view3D.saveScreenshot(file, "png");
        }
    }
    
    private class VTKExport implements RawDataExportService {
        @Override
        public void export(Writer fw) throws IOException {
            view3D.exportQuadArrays(fw);
        }

        @Override
        public String getFileExtension() {
            return "vtk";
        }
    }

    private class RawDataExport implements RawDataExportService {

        @Override
        public void export(Writer fw) {
            if (shapes == null || shapes.isEmpty()) {
                return;
            }
            try {
                String ls = System.getProperty("line.separator");
                DecimalFormat df_stress = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_STRESS);
                for (Mesh s : shapes) {
                    float[] coords = s.getVertices();
                    fw.write("n_x" + "\t"
                            + "n_y" + "\t"
                            + "n_xy" + ls);
                    for (int ii = 0; ii < coords.length; ii += 3) {
                        fw.write(df_stress.format(coords[ii]) + "\t"
                               + df_stress.format(coords[ii + 1]) + "\t"
                               + df_stress.format(coords[ii + 2]) + ls);
                    }
                    fw.write("----------------------------" + ls);
                }
            } catch (IOException ex) {
                Exceptions.printStackTrace(ex);
            }
        }

        @Override
        public String getFileExtension() {
            return "txt";
        }
    }

}
