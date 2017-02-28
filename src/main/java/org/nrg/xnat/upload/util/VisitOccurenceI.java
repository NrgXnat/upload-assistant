package org.nrg.util;

import java.util.Comparator;
import java.util.List;

import org.apache.commons.lang.StringUtils;
import org.nrg.upload.data.Subject;

public interface VisitOccurenceI {

	public abstract List<VisitModalityI> getModalities();

	public abstract String getKey();

	public abstract String getName();

	public abstract String getCode();
	
	public abstract void setSubject(Subject subject);
	
	public abstract Subject getSubject();
	

	public class VisitComparator  implements Comparator<VisitOccurenceI> {
        @Override
        public int compare(final VisitOccurenceI visit1, final VisitOccurenceI visit2) {
            if (visit1.equals(visit2)) {
                return 0;
            }

            final String name1 = visit1.getName();
            final String name2 = visit2.getName();

            final boolean isName1Blank = StringUtils.isBlank(name1);
            final boolean isName2Blank = StringUtils.isBlank(name2);

            if (isName1Blank && isName2Blank) {
                return 0;
            }
            if (isName1Blank) {
                return -1;
            }
            if (isName2Blank) {
                return 1;
            }

            return name1.compareTo(name2);
        }
    }


	String getStatus();

}