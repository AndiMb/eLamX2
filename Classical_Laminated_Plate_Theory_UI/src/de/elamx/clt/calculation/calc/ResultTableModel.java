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
package de.elamx.clt.calculation.calc;

import de.elamx.clt.CLT_Layer;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.StrengthCheck;
import de.elamx.clt.calculation.LayerResultContainer;
import de.elamx.core.GlobalProperties;
import de.elamx.laminate.Layer;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.ReserveFactor;
import java.text.DecimalFormat;
import java.util.HashMap;
import javax.swing.table.DefaultTableModel;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public class ResultTableModel extends DefaultTableModel {

    DecimalFormat dfStresses = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_STRESS);
    DecimalFormat dfStrains = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_STRAIN);
    DecimalFormat dfAngle = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_ANGLE);
    DecimalFormat dfThickness = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_THICKNESS);
    DecimalFormat dfRF = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_RESERVE_FACTOR);
    private static final String CLASS_PREFIX = "ResultTableModel.";
    private CLT_LayerResult[] layerResults;
    private String[] columnNames = null;
    private boolean showStresses = true;
    private boolean showMiddle = false;
    private String[] stressColumnNames = null;
    private String[] strainColumnNames = null;

    private HashMap<CLT_Layer, LayerResultContainer> containerMap = new HashMap<>();

    /**
     * Creates a new instance of TableModel_LT
     */
    public ResultTableModel() {
        String id = ResultTableModel.CLASS_PREFIX + "Table.caption.number";
        String number = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.name";
        String name = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.angle";
        String angle = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.zm";
        String zm = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.z";
        String z = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.sigmapar";
        String sigmapar = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.sigmanor";
        String sigmanor = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.tau";
        String tau = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.epsilonpar";
        String epsilonpar = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.epsilonnor";
        String epsilonnor = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.gamma";
        String gamma = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.failurecriteria";
        String criterion = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.minrf";
        String minrf = NbBundle.getMessage(ResultTableModel.class, id);
        id = ResultTableModel.CLASS_PREFIX + "Table.caption.minrfname";
        String minrfname = NbBundle.getMessage(ResultTableModel.class, id);
        columnNames = new String[]{number,
            name,
            angle,
            zm,
            z,
            sigmapar,
            sigmanor,
            tau,
            criterion,
            minrf,
            minrfname};
        stressColumnNames = new String[]{
            sigmapar,
            sigmanor,
            tau};
        strainColumnNames = new String[]{
            epsilonpar,
            epsilonnor,
            gamma};
    }

    /*
     * Returns the number of columns
     *
     * @returns int
     */
    @Override
    public int getColumnCount() {
        int col = 0;
        if (columnNames != null) {
            col = columnNames.length;
        }
        return col;
    }

    /*
     * Returns the number of rows
     *
     * @returns int
     */
    @Override
    public int getRowCount() {
        int row = 0;
        if (layerResults != null) {
            row = getRowsPerLayer() * layerResults.length;
        }
        return row;
    }

    /*
     * Returns the column name
     *
     * @params col the column to query
     */
    @Override
    public String getColumnName(int col) {
        return columnNames[col];
    }

    /*
     * Returns the value at a desired position
     *
     * @params row the row
     * @params col the column
     * @returns Object
     */
    @Override
    public Object getValueAt(int row, int col) {
        CLT_LayerResult result = layerResults[getLayerIndex(row)];
        int rowsPerLayer = getRowsPerLayer();
        StrengthCheck.Position position = row % rowsPerLayer == 0 ? StrengthCheck.Position.TOP
                : row % rowsPerLayer == rowsPerLayer - 1 ? StrengthCheck.Position.BOTTOM : StrengthCheck.Position.MIDDLE;
        ReserveFactor reserveFactor = position.getReserveFactor(result);
        double zm = result.getClt_layer().getZm();
        double half = result.getLayer().getThickness() / 2.0;
        if (col < 4 && position != StrengthCheck.Position.TOP) {
            return "";
        }
        switch (col) {
            case 0:
                return result.getLayer().getNumber();
            case 1:
                return result.getLayer().getName();
            case 2:
                return dfAngle.format(result.getLayer().getAngle());
            case 3:
                return dfThickness.format(zm);
            case 4:
                return dfThickness.format(switch (position) {
                    case TOP -> zm + half;
                    case MIDDLE -> zm;
                    case BOTTOM -> zm - half;
                });
            case 5:
            case 6:
            case 7:
                StressStrainState state = switch (position) {
                    case TOP -> result.getSss_upper();
                    case MIDDLE -> result.getSss_middle();
                    case BOTTOM -> result.getSss_lower();
                };
                return showStresses ? dfStresses.format(state.getStress()[col - 5]) : dfStrains.format(state.getStrain()[col - 5]);
            case 8:
                return getCriterionText(result.getLayer(), reserveFactor);
            case 9:
                return dfRF.format(reserveFactor.getMinimalReserveFactor());
            case 10:
                return reserveFactor.getFailureName();
            default:
                return 0.0;
        }
    }

    /** @return maßgebendes Kriterium, bei einem Bruchteil der Last mit dem Lastniveau */
    static String getCriterionText(Layer layer, ReserveFactor reserveFactor) {
        // Nicht berechenbare Ergebnisse stammen von keinem Kriterium
        String name = (reserveFactor.getCriterion() == null ? layer.getCriterion() : reserveFactor.getCriterion()).getDisplayName();
        return reserveFactor.getLevel() == 1.0 ? name
                : NbBundle.getMessage(ResultTableModel.class, CLASS_PREFIX + "level", name, GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_RESERVE_FACTOR).format(reserveFactor.getLevel()));
    }

    /** @return Index der Lage, zu der die Zeile gehört */
    public int getLayerIndex(int row) {
        return row / getRowsPerLayer();
    }

    private int getRowsPerLayer() {
        return layerResults.length > 0 && layerResults[0].hasMiddle() && showMiddle ? 3 : 2;
    }

    public boolean isShowMiddle() {
        return showMiddle;
    }

    /** @param showMiddle ob auch die Schichtmitte gezeigt wird, sofern die Ergebnisse sie enthalten */
    public void setShowMiddle(boolean showMiddle) {
        this.showMiddle = showMiddle;
    }

    /*
     * Returns the class of the Column
     *
     * @params col the column to query
     * @returns Class
     */
    @Override
    public Class<?> getColumnClass(int col) {
        return getValueAt(0, col).getClass();
    }

    /*
     * Returns true if the cell is editable, else false
     *
     * @params rowindex the desired row
     * @params columnindex the desired column
     */
    @Override
    public boolean isCellEditable(int rowindex, int columnindex) {
        return false;
    }

    @Override
    public void setValueAt(Object aValue, int row, int column) {
    }

    public boolean isShowStresses() {
        return showStresses;
    }

    public void setShowStresses(boolean showStresses) {
        this.showStresses = showStresses;
        if (this.showStresses) {
            System.arraycopy(stressColumnNames, 0, columnNames, 5, stressColumnNames.length);
        } else {
            System.arraycopy(strainColumnNames, 0, columnNames, 5, strainColumnNames.length);
        }
        //this.fireTableDataChanged();
        this.fireTableStructureChanged();
    }

    public void setLayerResults(CLT_LayerResult[] results) {
        this.layerResults = results;
        HashMap<CLT_Layer, LayerResultContainer> newMap = new HashMap<>();
        if (results != null) {
            for (CLT_LayerResult cLT_LayerResult : results) {
                LayerResultContainer l = containerMap.remove(cLT_LayerResult.getClt_layer());
                if (l == null) {
                    newMap.put(cLT_LayerResult.getClt_layer(), new LayerResultContainer(cLT_LayerResult));
                } else {
                    l.setLayerResult(cLT_LayerResult);
                    newMap.put(cLT_LayerResult.getClt_layer(), l);
                }
            }
            for (LayerResultContainer resCont : containerMap.values()) {
                resCont.setLayerResult(null);
            }
        }
        containerMap = newMap;
        this.fireTableDataChanged();
    }

    /*public CLT_LayerResult getLayerResultAtRow(int index){
        return layerResults[index/2];
    }*/
    public LayerResultContainer getLayerResultContainerForRow(int index) {
        CLT_Layer l = layerResults[getLayerIndex(index)].getClt_layer();
        return containerMap.get(l);
    }

    public void clear() {
        for (LayerResultContainer resCont : containerMap.values()) {
            resCont.setLayerResult(null);
        }
    }
}
