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
package de.elamx.laminate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

/**
 *
 * @author Andreas Hauffe
 */
public class ELamXObjectUpdateObserver implements Comparator<ELamXObject>{
    
    // je Thread einer: Optimierungen bauen Laminate im Hintergrund auf, während der Nutzer eingibt
    private static final ThreadLocal<ELamXObjectUpdateObserver> instance = new ThreadLocal<>();
    
    private ELamXObject source = null;
    
    private ArrayList<ELamXObject> objects = new ArrayList<>();
    
    public ELamXObjectUpdateObserver(ELamXObject source){
        this.source = source;
    }

    public ELamXObject getSource() {
        return source;
    }
    
    public static void setActual(ELamXObjectUpdateObserver inst){
        instance.set(inst);
    }
    
    public static ELamXObjectUpdateObserver getActual(){
        return instance.get();
    }
    
    public void addELamXObject(ELamXObject eObject){
        objects.add(eObject);
    }
    
    public void informAllELamXObjects(){
        try {
            Collections.sort(objects, this);
            for (ELamXObject eLamXObject : objects) {
                eLamXObject.update();
            }
        } finally {
            // Nach einer Ausnahme würden noch als geändert markierte Objekte nie wieder aktualisiert.
            for (ELamXObject eLamXObject : objects) {
                eLamXObject.setChanged(false);
            }
            objects.clear();
            source = null;
            instance.remove();
        }
    }

    @Override
    public int compare(ELamXObject o1, ELamXObject o2) {
        // ab Java 7 sollte Integer.compare(a,b) verwendet werden!!!
        return Integer.compare(o1.getUpdatePriority(), o2.getUpdatePriority());
    }
}
