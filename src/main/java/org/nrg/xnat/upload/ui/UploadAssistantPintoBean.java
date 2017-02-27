package org.nrg.xnat.upload.ui;

import com.google.common.base.Function;
import com.google.common.base.Joiner;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import org.apache.commons.lang3.StringUtils;
import org.nrg.framework.pinto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * Contains command-line parameters and values.
 */
public class UploadAssistantPintoBean extends AbstractPintoBean {
    public UploadAssistantPintoBean(final Object parent, String[] arguments) throws PintoException {
        super(parent, arguments);
    }

    /**
     * Indicates the project to which data should be uploaded.
     *
     * @param project The ID of the project to which you want to upload data. 
     */
    @Parameter(value = "p", longOption = "project", argCount = ArgCount.OneArgument, help = "Indicates the project to which data should be uploaded.")
    public void setProject(final String project) {
        _project = project;
    }

    /**
     * Returns the project specified for data upload.
     *
     * @return The project specified for data upload.
     */
    @Value("p")
    public String getProject() {
        return _project;
    }

    /**
     * Indicates the subject to which data should be uploaded.
     *
     * @param subject The ID of the subject to which you want to upload data. 
     */
    @Parameter(value = "p", longOption = "subject", argCount = ArgCount.OneArgument, help = "Indicates the subject to which data should be uploaded.")
    public void setSubject(final String subject) {
        _subject = subject;
    }

    /**
     * Returns the subject specified for data upload.
     *
     * @return The subject specified for data upload.
     */
    @Value("p")
    public String getSubject() {
        return _subject;
    }

    /**
     * Indicates a path to extended or override properties files.
     *
     * @param files Path(s) to one or more properties files.
     */
    @Parameter(value = "props", longOption = "properties", argCount = ArgCount.OneToN, help = "Indicates the location of one or more properties files that should be used to extend the available properties or override existing properties.")
    public void setPropertiesFilePaths(final List<String> files) {
        _fileSpecs.addAll(files);
    }

    /**
     * Returns the paths specified for properties files. Call {@link #getPropertiesFiles()} to get the files referenced
     * by these arguments or {@link #getPropertiesFromFiles()} to retrieve all of the properties from the specified
     * files.
     *
     * @return The paths specified for properties files.
     */
    @Value("props")
    public List<String> getPropertiesFilePaths() {
        return _fileSpecs;
    }

    /**
     * Gets file objects for each of the paths specified for the "-props" command-line parameter.
     *
     * @return A list of file objects.
     */
    public List<File> getPropertiesFiles() {
        if (_fileSpecs.size() > 0 && _files.size() == 0) {
            _files.addAll(Lists.transform(getPropertiesFilePaths(), new Function<String, File>() {
                @Override
                public File apply(final String path) {
                    if (StringUtils.isBlank(path)) {
                        return null;
                    }
                    return Paths.get(path).toFile();
                }
            }));
        }
        return _files;
    }

    /**
     * Processes all of the {@link #getPropertiesFiles()} files specified for the "-props" command-line parameter} and
     * loads them into a single properties object in the order specified. This means that properties in the the last
     * properties file specified will override any values set for properties with the same name.
     *
     * @return The properties and values from any property files specified for the "-props" command-line parameter.
     */
    public Properties getPropertiesFromFiles() {
        final Properties properties = new Properties();
        for (final File file : getPropertiesFiles()) {
            try (final FileReader reader = new FileReader(file)) {
                properties.load(reader);
            } catch (FileNotFoundException e) {
                _missing.add(file.getPath());
            } catch (IOException e) {
                _log.warn("An error occurred trying to read the file " + file.getPath(), e);
            }
        }
        return properties;
    }

    @Override
    public void validate() throws PintoException {
        getPropertiesFromFiles();
        if (_missing.size() > 0) {
            throw new PintoException(PintoExceptionType.Configuration, "The following files were specified with the \"-p\" command-line parameter but can't be located: " + Joiner.on(", ").join(_missing));
        }
    }

    private static final Logger _log = LoggerFactory.getLogger(UploadAssistantPintoBean.class);

    private final List<String> _fileSpecs = Lists.newArrayList();
    private final List<File>   _files     = Lists.newArrayList();
    private final Set<String>  _missing   = Sets.newHashSet();

    private String _project;
    private String _subject;
}
