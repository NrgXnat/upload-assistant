/*
 * upload-assistant: org.nrg.xnat.upload.ui.UIUtils
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import com.google.common.base.Predicates;
import com.google.common.base.Strings;
import com.google.common.collect.Collections2;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONException;
import org.json.JSONObject;
import org.nrg.xnat.upload.data.SessionVariable;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.net.MalformedURLException;
import java.net.URL;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.Map;

public class UIUtils {
    private UIUtils() {
    }

    public static final String DEFAULT_DATE_FORMAT = "d MMM yyyy";

    public static Frame findParentFrame(final Component component) {
        for (Component c = component; null != c; c = c.getParent()) {
            if (c instanceof Frame) {
                return (Frame) c;
            }
        }
        return null;
    }

    /**
     * Returns a URL trimmed of trailing slashes.
     *
     * @param url The URL to create.
     *
     * @return A URL with no trailing slash.
     */
    public static URL getCleanUrl(final String url) {
        try {
            return getUrlExtrapolateProtocol(url.endsWith("/") ? StringUtils.removeEnd(url, "/") : url);
        } catch (MalformedURLException e) {
            throw new RuntimeException(e);    // can't imagine how this would happen
        }
    }

    /**
     * Returns a URL trimmed of trailing slashes.
     *
     * @param url The URL to create.
     *
     * @return A URL with no trailing slash.
     */
    public static URL getCleanUrl(final URL url) {
        if (url.toString().endsWith("/")) {
            return getCleanUrl(url.toString());
        }
        return url;
    }

    public static URL getUrlExtrapolateProtocol(final URL url) {
        if (StringUtils.isNotBlank(url.getProtocol())) {
            return url;
        }
        try {
            return url.getPort() == -1 ? new URL("https", url.getHost(), url.getPath()) : new URL("https", url.getHost(), url.getPort(), url.getPath());
        } catch (MalformedURLException e) {
            // This should never happen because we already know that the URL is well formed.
            _log.error("Something that shouldn't have happened happened: a previously well-formed URL created a malformed URL: " + url.toString(), e);
            return null;
        }
    }

    public static URL getUrlExtrapolateProtocol(final String url) throws MalformedURLException {
        try {
            return new URL(url);
        } catch (MalformedURLException e) {
            if (!url.matches("^http[s]?://")) {
                return new URL("https://" + url);
            }
            throw e;
        }
    }

    /**
     * Handles application errors in a consistent way.
     *
     * @param component The component from which the error was dispatched.
     * @param throwable A <b>Throwable</b> error object.
     */
    public static void handleApplicationError(Component component, Throwable throwable) {
        String message = throwable.getMessage();
        String formattedMessage = StringUtils.isBlank(message) ? "" : message + "\n";
        handleApplicationError(component, "Found exception of type: " + throwable.getClass().getName() + "\n" + formattedMessage + formatStackTrace(throwable.getStackTrace()));
    }

    /**
     * Handles user errors in a consistent way. This is similar to the {@link #handleApplicationError(Component, String)}
     * method, but doesn't log the error since there's no need to debug it.
     *
     * @param component The component from which the error was dispatched.
     * @param message   A message indicating the error.
     */
    public static void handleUserError(Component component, String message) {
        handleUserError(component, message, "error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Handles user errors in a consistent way. This is similar to the {@link #handleApplicationError(Component, String, String, int)}
     * method, but doesn't log the error since there's no need to debug it.
     *
     * @param component   The component from which the error was dispatched.
     * @param message     A message indicating the error.
     * @param title       The title for the error message.
     */
    public static void handleUserError(final Component component, final String message, final String title) {
        handleUserError(component, message, title, JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Handles user errors in a consistent way. This is similar to the {@link #handleApplicationError(Component, String, String, int)}
     * method, but doesn't log the error since there's no need to debug it.
     *
     * @param component   The component from which the error was dispatched.
     * @param message     A message indicating the error.
     * @param title       The title for the error message.
     * @param messageType The type of error display.
     */
    public static void handleUserError(final Component component, final String message, final String title, final int messageType) {
        if (component != null) {
            JOptionPane.showMessageDialog(component, message, StringUtils.isNotBlank(title) ? title : Messages.getMessage("error.title.generic"), messageType);
        }
    }

    /**
     * Handles application errors in a consistent way.
     *
     * @param component The component from which the error was dispatched.
     * @param message   A message indicating the error.
     */
    public static void handleApplicationError(Component component, String message) {
        handleApplicationError(component, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Handles application errors in a consistent way.
     *
     * @param component   The component from which the error was dispatched.
     * @param message     A message indicating the error.
     * @param title       The title for the error message.
     * @param messageType The type of error display.
     */
    public static void handleApplicationError(Component component, String message, String title, int messageType) {
        Logger log;
        if (component != null) {
            if (StringUtils.isBlank(title)) {
                title = "Error";
            }
            JOptionPane.showMessageDialog(component, message, title, messageType);
            log = LoggerFactory.getLogger(component.getClass());
        } else {
            log = _log;
        }
        log.error(message);
    }

    /**
     * Displays a modal input box with the indicated message, title, and message type, which should be taken from the
     * <b>{@link JOptionPane}</b> class. The default value is set to the indicated value. Returns the input user value.
     *
     * @param component    The component from which the input request was dispatched.
     * @param defaultValue The default value to be populated.
     *
     * @return The value entered by the user.
     */
    public static String handleUrlClick(Component component, String defaultValue) {
        return (String) JOptionPane.showInputDialog(component,
                                                    Messages.getMessage(Messages.ERROR_MSG_NOURLSUPPORT),
                                                    Messages.getMessage(Messages.ERROR_TITLE_NOURLSUPPORT),
                                                    JOptionPane.ERROR_MESSAGE, null, null, defaultValue);
    }

    public static String formatStackTrace(StackTraceElement[] elements) {
        if (elements == null || elements.length == 0) {
            return "";
        }
        StringBuilder buffer = new StringBuilder();
        for (StackTraceElement element : elements) {
            buffer.append(element.toString()).append("\n");
        }
        return buffer.toString();
    }

    public static boolean getConfirmSessionDatePage() {
        return Boolean.parseBoolean(System.getProperty("verification.date.display", "true"));
    }

    public static Date parseDate(final String scanDate) {
        if (StringUtils.isBlank(scanDate)) {
            return null;
        }
        try {
            return PARSER_CAL.parse(scanDate);
        } catch (ParseException e) {
            try {
                return PARSER_SQL.parse(scanDate);
            } catch (ParseException e1) {
                return null;
            }
        }
    }

    private static final DateFormat PARSER_SQL = new SimpleDateFormat("yyyy-MM-dd");
    private static final DateFormat PARSER_CAL = new SimpleDateFormat("MM/dd/yyyy HH:mm");

    private static final Logger _log = LoggerFactory.getLogger(UIUtils.class);

    // TODO: this is duplicate of method in Study
    public static JSONObject buildCommitEntity(final Map<?, ?> params) {
        final JSONObject entity = new JSONObject();
        final Collection<?> vars = (Collection<?>) params.get(AssignSessionVariablesPage.PRODUCT_NAME);
        if (null == vars) {
            _log.error("session variables not assigned in {}", params);
        } else {
            for (final Object o : vars) {
                if (o instanceof SessionVariable) {
                    final SessionVariable v = (SessionVariable) o;
                    final String path = v.getExportField();
                    if (!Strings.isNullOrEmpty(path)) {
                        try {
                            entity.put(path, v.getValue());
                        } catch (JSONException exception) {
                            String message = "unable to assign session variable " + path;
                            _log.error(message, exception);
                        }
                    }
                }
            }
        }
        _log.trace("Built commit entity: {}", entity);
        return entity;
    }

    public static URL validateXnatServerUrl(final String url) throws MalformedURLException {
        return validateXnatServerUrl(getUrlExtrapolateProtocol(url));
    }

    public static URL validateXnatServerUrl(final URL url) throws MalformedURLException {
        if (StringUtils.isBlank(url.getHost())) {
            throw new MalformedURLException("host");
        }
        if (StringUtils.isNotBlank(url.getQuery())) {
            throw new MalformedURLException("query");
        }
        if (StringUtils.isNotBlank(url.getRef())) {
            throw new MalformedURLException("ref");
        }
        if (getXnatServerPathElements(url) > 1) {
            throw new MalformedURLException("path");
        }
        return getCleanUrl(getUrlExtrapolateProtocol(url));
    }

    public static int getXnatServerPathElements(final URL url) {
        return Collections2.filter(Arrays.asList(url.getPath().split("/")), Predicates.not(Predicates.equalTo(""))).size();
    }

    public static String formatXnatServerName(final String url, final String username) {
        try {
            return formatXnatServerName(validateXnatServerUrl(url), username);
        } catch (MalformedURLException e) {
            _log.error("The URL " + url + " is not valid, please try again.");
            return null;
        }
    }

    public static String formatXnatServerName(final URL url, final String username) {
        return StringUtils.defaultIfBlank(username, "<no user>") + " @ " + url.getHost() + (StringUtils.isNotBlank(url.getPath()) ? "/" + url.getPath() : "");
    }
}
