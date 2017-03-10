/*
 * upload-assistant: org.nrg.xnat.upload.util.Messages
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.util;

import org.apache.commons.lang3.StringUtils;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

public class Messages {
    public static final String VOCABULARY_ARCHIVE          = "vocabulary.archive";
    public static final String VOCABULARY_PREARCHIVE       = "vocabulary.prearchive";
    public static final String UPLOADRESULTPANEL_SUCCESS   = "uploadresultpanel.success";
    public static final String UPLOADRESULTPANEL_DEST_LINK = "uploadresultpanel.dest.link";
    public static final String ERROR_TITLE_NOURLSUPPORT    = "error.title.nourlsupport";
    public static final String ERROR_MSG_NOURLSUPPORT      = "error.msg.nourlsupport";

    private static ResourceBundle getResourceBundle() {
        if (_bundle == null) {
            _bundle = ResourceBundle.getBundle("org.nrg.xnat.upload.Messages");
        }
        return _bundle;
    }

    public static String getStepDescription(final Class<?> clazz) {
        return getResourceBundle().getString(StringUtils.lowerCase(clazz.getSimpleName()) + ".step");
    }

    public static String getLongDescription(final Class<?> clazz) {
        return getResourceBundle().getString(StringUtils.lowerCase(clazz.getSimpleName()) + ".description");
    }

    /**
     * Gets a message from the current with the specified key
     *
     * @param key The key for the resource to be retrieved.
     *
     * @return The requested resource.
     */
    public static String getMessage(final String key) {
        return getResourceBundle().getString(key);
    }

    /**
     * Gets a message from the current with the specified key and formats it with the specified values.
     *
     * @param key  The key for the resource to be retrieved.
     * @param args Objects to be injected into the formatted string.
     *
     * @return The requested resource formatted with the submitted arguments.
     */
    public static String getMessage(final String key, final Object... args) {
        return MessageFormat.format(getResourceBundle().getString(key), args);
    }

    /**
     * Sets the application resource bundle to the indicated locale.
     *
     * @param locale The desired locale.
     */
    public static void setLocale(final Locale locale) {
        _bundle = ResourceBundle.getBundle("org.nrg.xnat.upload.Messages", locale);
    }

    private static ResourceBundle _bundle;
}
