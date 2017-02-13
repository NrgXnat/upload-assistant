/*
 * org.nrg.upload.ui.ConfirmSessionDatePage
 * XNAT http://www.xnat.org
 * Copyright (c) 2014, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 *
 * Last modified 7/10/13 12:40 PM
 */
package org.nrg.upload.ui;

import com.toedter.calendar.JDateChooser;
import org.apache.commons.lang.StringUtils;
import org.json.JSONException;
import org.netbeans.spi.wizard.Wizard;
import org.netbeans.spi.wizard.WizardPage;
import org.netbeans.spi.wizard.WizardPanelNavResult;
import org.nrg.framework.ui.TraceableGridBagPanel;
import org.nrg.net.RestServer;
import org.nrg.upload.data.Project;
import org.nrg.upload.data.Subject;
import org.nrg.util.Utils;
import org.nrg.util.VisitModalityI;
import org.nrg.util.VisitOccurenceI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ExecutionException;

public final class ConfirmSessionDatePage extends WizardPage implements PropertyChangeListener, ChangeListener {
    public static final String PRODUCT_NAME = "*session-date*";

    private static final String STEP_DESCRIPTION = "Define visit details";
    private static final String LONG_DESCRIPTION = "Enter the visit details of the session you plan to upload";
    public static final String SESSION_DATE_MESSAGE = "<html><p>Please enter the date for the session you wish to upload. This date</p>" +
            "<p>must match the session's date or you will <i>not</i> be able to upload the</p>" +
            "<p>session to the XNAT server. The date will be verified once you have</p>" +
            "<p>selected the session you want to upload.</p></html>";
	public static final String SESSION_DATE_MESSAGE2 = "<html><p>Please enter the date and time for the session you wish to upload.</p>" +
			"<p>These values must match the session's date or you will <i>not</i> be</p>" +
			"<p>able to upload the session to the XNAT server. The date will be</p>" +
			"<p>verified once you have selected the session you want to upload.</p></html>";
	public static final String SESSION_DATE_LABEL = "<html><b>Verify session date:</b></html>";
    public static final String VISIT_LABEL = "<html><b>Visit:</b></html>";
    public static final String MODALITY_LABEL = "<html><b>Modality:</b></html>";
    public static final String SESSION_DATE_PROBLEM = "Enter a date for the session you intend to upload.";
    public static final String NO_DATE_DESCRIPTION = "I don't know the date or my session doesn't have a date.";
    private final Logger logger = LoggerFactory.getLogger(ConfirmSessionDatePage.class);
    private final JDateChooser _dateChooser = new JDateChooser(null, UIUtils.DEFAULT_DATE_FORMAT, JDateChooserTextFieldDataEditor.getInstance());
    private final JCheckBox _noDate = new JCheckBox(NO_DATE_DESCRIPTION, false);
    private JPanel container;
    private JSpinner spinner = null;
    private Project project;
    
    private final JList<VisitOccurenceI> visitList;
    private final DefaultListModel<VisitOccurenceI> listVisitModel = new DefaultListModel<>();
    
    private final JList<VisitModalityI> modalityList;
    private final DefaultListModel<VisitModalityI> listModalityModel = new DefaultListModel<>();

    private final RestServer xnat;

	private Dimension cachedSize;

    public static String getDescription() {
        return STEP_DESCRIPTION;
    }

    public ConfirmSessionDatePage(final RestServer xnat) {
        this.xnat = xnat;
        
        setLongDescription(LONG_DESCRIPTION);
        
        
        _dateChooser.addPropertyChangeListener("date", this);
        _noDate.addChangeListener(this);
        
        visitList = new JList<>(listVisitModel);
        visitList.setName(Constants.VISIT);
        visitList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
	    visitList.addListSelectionListener(new ListSelectionListener() {
			@Override
			public void valueChanged(ListSelectionEvent e) {
				int selectedIndex=((JList)e.getSource()).getSelectedIndex();
				if(selectedIndex>-1 && selectedIndex<listVisitModel.getSize()){
					VisitOccurenceI selectedVisit= listVisitModel.get(selectedIndex);
					logger.debug("selected visit "+ selectedVisit.getName());
	
			        putWizardData(Constants.VISIT, selectedVisit);
			        
					refreshVisitModalityList(selectedVisit); 
					
			        userInputReceived((Component) e.getSource(), e);
				}else{
					putWizardData(Constants.VISIT, null);
			        userInputReceived((Component) e.getSource(), e);
				}
			}
	    });
	    visitList.setSelectionModel(new DefaultListSelectionModel() {
			@Override
			public boolean isSelectedIndex(int selectedIndex) {
				if(selectedIndex>-1 && selectedIndex<listVisitModel.getSize()){
					VisitOccurenceI selectedVisit= listVisitModel.get(selectedIndex);
					
					if(StringUtils.equals(selectedVisit.getStatus(),"Complete")){
						return false;
					}else{
						return super.isSelectedIndex(selectedIndex);
					}
				}
				return super.isSelectedIndex(selectedIndex);
			}
		});

        modalityList = new JList<>(listModalityModel);
        modalityList.setName(Constants.MODALITY);
        modalityList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
	    modalityList.addListSelectionListener(new ListSelectionListener() {
			@Override
			public void valueChanged(ListSelectionEvent e) {
				try {
					int selectedIndex=((JList)e.getSource()).getSelectedIndex();
					if(selectedIndex>-1 && selectedIndex<listModalityModel.getSize()){
						VisitModalityI selectedVisit= listModalityModel.get(selectedIndex);
						
						if(selectedVisit==null || (!selectedVisit.isEnabled())){
							putWizardData(Constants.MODALITY, null);
							putWizardData(Constants.EXPECTED_MODALITY_LABEL, null);
						}else{
							logger.debug("selected modality "+ selectedVisit.getLabel());							
							putWizardData(Constants.MODALITY, selectedVisit);
							putWizardData(Constants.EXPECTED_MODALITY_LABEL, selectedVisit.getModality());
						}
					}else{
						putWizardData(Constants.MODALITY, null);
						putWizardData(Constants.EXPECTED_MODALITY_LABEL, null);
					}
				} catch (Exception e1) {
					logger.error("",e1);
				}
				
				userInputReceived((Component) e.getSource(), e);
			}
	    });
	    modalityList.setSelectionModel(new DefaultListSelectionModel() {
			@Override
			public boolean isSelectedIndex(int selectedIndex) {
				if(selectedIndex>-1 && selectedIndex<listModalityModel.getSize()){
					VisitModalityI selectedVisit= listModalityModel.get(selectedIndex);
					
					if(!selectedVisit.isEnabled()){
						return false;
					}else{
						return super.isSelectedIndex(selectedIndex);
					}
				}
				return super.isSelectedIndex(selectedIndex);
			}
		});
    }

    /**
     * Indicates whether the user can click the Next button.
     * @param stepName The name of the current step.
     * @param settings Any settings for the current step.
     * @param wizard The current wizard.
     * @return Returns <b>WizardPanelNavResult.REMAIN_ON_PAGE</b> if the user hasn't entered a confirmation date,
     *         <b>WizardPanelNavResult.PROCEED</b> otherwise.
     */
    @Override
    public WizardPanelNavResult allowNext(String stepName, Map settings, Wizard wizard) {
    	try {
			if(project.getVisitTemplate()!=null){
			    if (getWizardData(Constants.VISIT) == null) {
			        setProblem("Please select a visit.");
			        return WizardPanelNavResult.REMAIN_ON_PAGE;
			    }
			    if (getWizardData(Constants.MODALITY) == null) {
			        setProblem("Please select a visit modality.");
			        return WizardPanelNavResult.REMAIN_ON_PAGE;
			    }
			}
		} catch (InterruptedException e) {
			logger.error("",e);
		} catch (ExecutionException e) {
			logger.error("",e);
		}
    	
    	if(_noDate.isSelected()){
    		return WizardPanelNavResult.PROCEED;
    	}
        Date date = _dateChooser.getDate();
        if (date == null) {
            setProblem("You must enter a valid value for the session date.");
            return WizardPanelNavResult.REMAIN_ON_PAGE;
        }
        
        cachedSize=container.getSize();
        logger.debug("Dimensions: " +  container.getSize().width +"x"+ container.getSize().height);
        
        return WizardPanelNavResult.PROCEED;
    }

    /**
     * Indicates whether the user can click the Finish button.
     * @param stepName The name of the current step.
     * @param settings Any settings for the current step.
     * @param wizard The current wizard.
     * @return Returns <b>WizardPanelNavResult.REMAIN_ON_PAGE</b>: the user should never be able to finish from this
     *         step.
     */
    @Override
    public WizardPanelNavResult allowFinish(String stepName, Map settings, Wizard wizard) {
        return WizardPanelNavResult.REMAIN_ON_PAGE;
    }

    /**
     * Handles state-change events for the <b>JDateChooser</b> control. 
     * This catches changes by the user to the verification date 
     * control and forces a re-validation of the wizard page contents.
     * @param event The event raised by the property-change event.
     */
    @Override
    public void propertyChange(PropertyChangeEvent event) {
        logger.debug("Got event: " + event);
        if(!_noDate.isSelected()){
        	setDate();
        	userInputReceived(this, event);
        }
    }

    /**
     * Handles property-change events for the <b>JCheckBox</b> control. 
     * This catches changes by the user to the and forces a re-validation
     * of the wizard page contents.
     * @param event The event raised by the property-change event.
     */
	@Override
	public void stateChanged(ChangeEvent event) {
        logger.debug("Got event: " + event);
        if(_noDate == null || _dateChooser == null){
    		return;
    	}
        
        if(_noDate.isSelected()){
        	putWizardData(PRODUCT_NAME,"no_session_date");
        	_dateChooser.setDate(null);
        	_dateChooser.setEnabled(false);
          	 
        } else {
        	_dateChooser.setEnabled(true);
        }

		userInputReceived(this,event);
	}

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#recycle()
     */
    @Override
    protected void recycle() {
        removeAll();
    }
    
    private void setDate(){
    	if((_dateChooser.getDate()!=null)){
	    	Date d=Utils.trimDate(_dateChooser.getDate());
	    	if(spinner!=null){
	    		Date time=(Date)spinner.getValue();
	    		d.setHours(time.getHours());
	    		d.setMinutes(time.getMinutes());
	    	}
	        putWizardData(PRODUCT_NAME, d);
    	}
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#renderingPage()
     */
    @Override
    protected void renderingPage() {
        setBusy(true);
        initialize();
        logger.trace("rendering");

        container = new TraceableGridBagPanel();
        add(container);

        boolean requireDate=false;
        try {
        	requireDate = project.getRequireDateSetting();
        } catch (Exception exception) {
            logger.warn("Error when retrieving project require date setting", exception);
        }

        final Insets standardInsets = new Insets(5, 5, 5, 5);
            
        container.add(new JLabel(SESSION_DATE_LABEL), new GridBagConstraints() {{
            gridx = 0; gridy = 0; 
            ipadx = ipady = 5; 
            anchor = GridBagConstraints.FIRST_LINE_START; 
            insets = standardInsets; }});
        
        final JPanel dateOptions = new JPanel();
        dateOptions.setLayout(new FlowLayout(FlowLayout.LEADING));
        dateOptions.add(_dateChooser);

        if(requireDate){
        	//require time as well
        	spinner = new JSpinner();
            spinner.setModel(new SpinnerDateModel(Utils.trimDate(new Date()), null, null, Calendar.MINUTE));
            spinner.setEditor(new JSpinner.DateEditor(spinner, "HH:mm"));
            spinner.addPropertyChangeListener(new PropertyChangeListener() {
				@Override
				public void propertyChange(PropertyChangeEvent evt) {
					if(!_noDate.isSelected()){
			            setDate();
			        }
				}
			});
            dateOptions.add(spinner);
        }

        container.add(dateOptions, new GridBagConstraints() {{
            gridx = 1; gridy = 0;
            ipadx = ipady = 5;
            anchor = GridBagConstraints.FIRST_LINE_START;
            fill = GridBagConstraints.HORIZONTAL;
            insets = standardInsets; }});
        
        if(requireDate){
        	container.add(new JLabel(SESSION_DATE_MESSAGE), new GridBagConstraints() {{
	            gridx = 1; gridy = 1;
	            ipadx = ipady = 5;
	            anchor = GridBagConstraints.FIRST_LINE_START;
	            fill = GridBagConstraints.HORIZONTAL;
	            insets = standardInsets; }});
        } else {
        	container.add(new JLabel(SESSION_DATE_MESSAGE2), new GridBagConstraints() {{
	            gridx = 1; gridy = 1;
	            ipadx = ipady = 5;
	            anchor = GridBagConstraints.FIRST_LINE_START;
	            fill = GridBagConstraints.HORIZONTAL;
	            insets = standardInsets; }});
        	container.add(_noDate, new GridBagConstraints() {{
	            gridx = 1; gridy = 2;
	            ipadx = ipady = 5;
	            anchor = GridBagConstraints.FIRST_LINE_START;
	            fill = GridBagConstraints.HORIZONTAL;
	            insets = standardInsets; }});
        }
        
        try {
			if(project.getVisitTemplate()!=null){
			    if (null != project) {
			        refreshVisitList();
			    }
			    if (null != project) {
			        refreshVisitModalityList(null);
			    }
				
				container.add(new JSeparator(SwingConstants.HORIZONTAL), new GridBagConstraints() {{
		            gridy = 2; 
		            ipadx = ipady = 3; 
		            anchor = GridBagConstraints.FIRST_LINE_START; 
		            gridwidth=3;
		            fill = GridBagConstraints.HORIZONTAL;
		            insets = standardInsets; }});
				
				container.add(new JLabel(VISIT_LABEL), new GridBagConstraints() {{
					gridx = 0; gridy = 4; 
		            ipadx = ipady = 5; 
		            anchor = GridBagConstraints.FIRST_LINE_START; 
		            insets = standardInsets; }});
				container.add(new JLabel(MODALITY_LABEL), new GridBagConstraints() {{
			    	gridx = 1; gridy = 4; 
		            ipadx = ipady = 5; 
		            anchor = GridBagConstraints.FIRST_LINE_START; 
		            insets = standardInsets; }});
				
				container.add(new JScrollPane(visitList), new GridBagConstraints() {{
		            gridx = 0; gridy = 5; 
		            ipadx = ipady = 5; 
		            anchor = GridBagConstraints.FIRST_LINE_START; 
		            fill = GridBagConstraints.HORIZONTAL;
		            insets = standardInsets; }});

			    
			    container.add(new JScrollPane(modalityList), new GridBagConstraints() {{
		            gridx = 1; gridy = 5; 
		            ipadx = ipady = 5; 
		            anchor = GridBagConstraints.FIRST_LINE_START; 
		            fill = GridBagConstraints.HORIZONTAL;
		            insets = standardInsets; }});

			}
		} catch (InterruptedException e) {
			logger.error("",e);
		} catch (ExecutionException e) {
			logger.error("",e);
		}
        
        setProblem(SESSION_DATE_PROBLEM);
	    
        setBusy(false);
    }

	/*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#validateContents(java.awt.Component, java.lang.Object)
     */
    @Override
    protected String validateContents(final Component component, final Object event) {
        if (!(_dateChooser.getDate() != null || _noDate.isSelected())) {
        	return "";
        }
        try {
			if(project.getVisitTemplate()!=null){
			    if (getWizardData(Constants.VISIT) == null) {
			        return "";
			    }
			    if (getWizardData(Constants.MODALITY) == null) {
			        return "";
			    }
			}
		} catch (InterruptedException e) {
			logger.error("",e);
		} catch (ExecutionException e) {
			logger.error("",e);
		}
        return null;
    }
    
    /**
     * Initializes all incoming data from the wizard's data map.
     */
    private void initialize() {
        project = (Project) getWizardData(SelectProjectPage.PRODUCT_NAME);
    }
    

    /**
     * Refreshes the list of visits in the current project.
     *
     * @param selection item in the visits list to be selected after refresh
     */
    void refreshVisitList(final Object selection) {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        final Project project = (Project) getWizardData(SelectProjectPage.PRODUCT_NAME);
        final Subject subject = (Subject) getWizardData(SelectSubjectPage.PRODUCT_NAME);
        putWizardData(Constants.VISIT, null);

        listVisitModel.removeAllElements();
        try {
            for (final VisitOccurenceI vo : project.getVisitTemplate().getVisits()) {
            	vo.setSubject(subject);
                listVisitModel.addElement(vo);
            }
        } catch (InterruptedException retry) {
            logger.info("visit retrieval interrupted, retrying", retry);
        } catch (ExecutionException e) {
            final Throwable cause = e.getCause();
            if (cause instanceof IOException) {
                final Object[] options = {"Retry", "Cancel"};
                final int n = JOptionPane.showOptionDialog(ConfirmSessionDatePage.this,
                        "Unable to contact " + xnat,
                        "Network error",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.ERROR_MESSAGE,
                        null,
                        options,
                        options[0]);
                logger.error("error getting visit list; retrying at user request", cause);
            } else if (cause instanceof JSONException) {
                final Object[] options = {"Retry", "Cancel"};
                final int n = JOptionPane.showOptionDialog(ConfirmSessionDatePage.this,
                        "Received invalid response from " + xnat,
                        "Server error",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.ERROR_MESSAGE,
                        null,
                        options,
                        options[0]);
                logger.error("error getting bisit list; retrying at user request", cause);
            } else {
                logger.error("error getting visit list for " + project, cause);
                logger.info("will retry in 1000 ms");
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ignore) {
                    JOptionPane.showMessageDialog(null, "Got an exception: " + ignore.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
                    
        setCursor(Cursor.getDefaultCursor());
    }

    /**
     * Refreshes the list of subjects in the current project, re-selecting
     * the current selection after refresh is complete.
     */
    void refreshVisitList() {
    	refreshVisitList(getWizardData(Constants.VISIT));
    }
    
    private void selectVisit(Object selection) {
        if (listVisitModel.contains(selection)) {
            visitList.setSelectedValue(selection, true);
        }
    }

    private void refreshVisitModalityList(final VisitOccurenceI visit) {
    	setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        final Subject subject = (Subject) getWizardData(SelectSubjectPage.PRODUCT_NAME);
        putWizardData(Constants.MODALITY, null);
        listModalityModel.removeAllElements();
        if(visit!=null){
	        for (final VisitModalityI vo : visit.getModalities()) {
	        	vo.setSubject(subject);
	        	listModalityModel.addElement(vo);
	        }
        }
        setCursor(Cursor.getDefaultCursor());
	}

}
