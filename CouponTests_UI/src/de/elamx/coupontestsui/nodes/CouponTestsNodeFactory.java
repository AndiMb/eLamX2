/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and
 *  numerical methods.
 *
 *  Further information can be found here:
 *  http://www.elamx.de
 *
 *  Copyright (C) 2026 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.coupontestsui.nodes;

import de.elamx.laminate.eLamXLookup;
import de.elamx.coupontestsui.CouponTestData;
import java.util.Comparator;
import java.util.List;
import org.openide.nodes.ChildFactory;
import org.openide.nodes.Node;
import org.openide.util.Lookup;
import org.openide.util.LookupEvent;
import org.openide.util.LookupListener;

public class CouponTestsNodeFactory extends ChildFactory<CouponTestData> implements LookupListener {

    private final Lookup.Result<CouponTestData> result;

    @SuppressWarnings("this-escape")
    public CouponTestsNodeFactory() {
        result = eLamXLookup.getDefault().lookupResult(CouponTestData.class);
        result.addLookupListener(this);
    }

    @Override
    protected boolean createKeys(List<CouponTestData> list) {
        list.addAll(result.allInstances());
        list.sort(Comparator.comparing(CouponTestData::getName, String.CASE_INSENSITIVE_ORDER));
        return true;
    }

    @Override
    protected Node createNodeForKey(CouponTestData key) {
        return new CouponTestNode(key);
    }

    @Override
    public void resultChanged(LookupEvent ev) {
        refresh(true);
    }
}
