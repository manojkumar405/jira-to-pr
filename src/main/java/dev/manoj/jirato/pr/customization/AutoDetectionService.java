package dev.manoj.jirato.pr.customization;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Auto-detects project customization rules by reading existing configuration files.
 * Eliminates the need for manual .jira-to-pr.yml by inferring rules from what already exists.
 *
 * Supported file types:
 * - Java: pom.xml, build.gradle, checkstyle.xml, spotbugs.xml, pmd.xml
 * - JavaScript/TypeScript: package.json, tsconfig.json, .eslintrc, .prettierrc, jest.config.js
 * - Python: setup.py, pyproject.toml, .flake8, .pylintrc
 * - General: .editorconfig, .gitignore, README.md, Makefile
 */
@Service
public class AutoDetectionService {

    private static final Logger log = LoggerFactory.getLogger(AutoDetectionService.class);

    public ProjectCustomization detect(Path repoPath) {
        if (repoPath == null || !Files.exists(repoPath)) {
            log.warn("Repository path does not exist: {}", repoPath);
            return new ProjectCustomization();
        }

        ProjectCustomization customization = new ProjectCustomization();
        log.info("Auto-detecting customization from: {}", repoPath);

        // Detect project type and language
        detectProjectType(customization, repoPath);

        // Detect coding standards from various config files
        detectCodingStandards(customization, repoPath);

        // Detect architecture rules
        detectArchitectureRules(customization, repoPath);

        // Detect test configuration
        detectTestConfig(customization, repoPath);

        // Detect code review config
        detectCodeReviewConfig(customization, repoPath);

        // Detect ignore patterns from .gitignore
        detectIgnorePatterns(customization, repoPath);

        // Detect repository metadata
        detectRepositoryInfo(customization, repoPath);

        log.info("Auto-detection complete: {} fields populated", countPopulatedFields(customization));
        return customization;
    }

    private void detectProjectType(ProjectCustomization customization, Path repoPath) {
        ProjectCustomization.RepositoryInfo info = customization.getRepositoryInfo();

        // Check for Java projects
        if (Files.exists(repoPath.resolve("pom.xml"))) {
            info.setBuildTool("Maven");
            info.setPrimaryLanguage("Java");
            info.setPackageManager("Maven");
        } else if (Files.exists(repoPath.resolve("build.gradle")) ||
                   Files.exists(repoPath.resolve("build.gradle.kts"))) {
            info.setBuildTool("Gradle");
            info.setPrimaryLanguage("Java");
            info.setPackageManager("Gradle");
        }

        // Check for Node.js projects
        if (Files.exists(repoPath.resolve("package.json"))) {
            info.setPrimaryLanguage("TypeScript/JavaScript");
            info.setPackageManager("npm");
            if (Files.exists(repoPath.resolve("yarn.lock"))) {
                info.setPackageManager("yarn");
            } else if (Files.exists(repoPath.resolve("pnpm-lock.yaml"))) {
                info.setPackageManager("pnpm");
            }
        }

        // Check for Python projects
        if (Files.exists(repoPath.resolve("setup.py")) ||
            Files.exists(repoPath.resolve("pyproject.toml"))) {
            info.setPrimaryLanguage("Python");
            info.setPackageManager("pip");
        }

        // Try to detect branch strategy from .git/config or common patterns
        detectBranchStrategy(info, repoPath);
    }

    private void detectBranchStrategy(ProjectCustomization.RepositoryInfo info, Path repoPath) {
        Path gitConfig = repoPath.resolve(".git").resolve("config");
        if (Files.exists(gitConfig)) {
            try {
                String content = Files.readString(gitConfig);
                if (content.contains("develop") || content.contains("feature/")) {
                    info.setBranchStrategy("Gitflow");
                } else if (content.contains("main") || content.contains("master")) {
                    info.setBranchStrategy("Trunk-based");
                }
            } catch (Exception e) {
                // Ignore errors reading git config
            }
        }
    }

    private void detectCodingStandards(ProjectCustomization customization, Path repoPath) {
        ProjectCustomization.CodingStandards standards = customization.getCodingStandards();

        // Parse pom.xml for coding standards
        Path pomXml = repoPath.resolve("pom.xml");
        if (Files.exists(pomXml)) {
            parsePomXmlForStandards(standards, pomXml);
        }

        // Parse checkstyle.xml
        Path checkstyle = repoPath.resolve("checkstyle.xml");
        if (!Files.exists(checkstyle)) {
            checkstyle = repoPath.resolve("config").resolve("checkstyle").resolve("checkstyle.xml");
        }
        if (Files.exists(checkstyle)) {
            parseCheckstyleXml(standards, checkstyle);
        }

        // Parse .editorconfig
        Path editorconfig = repoPath.resolve(".editorconfig");
        if (Files.exists(editorconfig)) {
            parseEditorconfig(standards, editorconfig);
        }

        // Parse package.json for JS/TS projects
        Path packageJson = repoPath.resolve("package.json");
        if (Files.exists(packageJson)) {
            parsePackageJsonForStandards(standards, packageJson);
        }

        // Parse tsconfig.json
        Path tsconfig = repoPath.resolve("tsconfig.json");
        if (Files.exists(tsconfig)) {
            parseTsconfig(standards, tsconfig);
        }

        // Parse .eslintrc
        Path eslintRc = repoPath.resolve(".eslintrc");
        if (!Files.exists(eslintRc)) {
            eslintRc = repoPath.resolve(".eslintrc.json");
        }
        if (!Files.exists(eslintRc)) {
            eslintRc = repoPath.resolve(".eslintrc.js");
        }
        if (Files.exists(eslintRc)) {
            parseEslintrc(standards, eslintRc);
        }

        // Parse .prettierrc
        Path prettierRc = repoPath.resolve(".prettierrc");
        if (!Files.exists(prettierRc)) {
            prettierRc = repoPath.resolve(".prettierrc.json");
        }
        if (Files.exists(prettierRc)) {
            parsePrettierrc(standards, prettierRc);
        }

        // Parse pyproject.toml for Python projects
        Path pyproject = repoPath.resolve("pyproject.toml");
        if (Files.exists(pyproject)) {
            parsePyprojectToml(standards, pyproject);
        }

        // Parse .flake8 for Python
        Path flake8 = repoPath.resolve(".flake8");
        if (!Files.exists(flake8)) {
            flake8 = repoPath.resolve("setup.cfg");
        }
        if (Files.exists(flake8)) {
            parseFlake8(standards, flake8);
        }
    }

    private void parsePomXmlForStandards(ProjectCustomization.CodingStandards standards, Path pomXml) {
        try (FileInputStream fis = new FileInputStream(pomXml.toFile())) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new InputStreamReader(fis, StandardCharsets.UTF_8)));
            doc.getDocumentElement().normalize();

            // Extract Java version
            NodeList properties = doc.getElementsByTagName("properties");
            if (properties.getLength() > 0) {
                Element props = (Element) properties.item(0);
                NodeList children = props.getChildNodes();
                for (int i = 0; i < children.getLength(); i++) {
                    Element child = (Element) children.item(i);
                    if ("java.version".equals(child.getTagName()) ||
                        "maven.compiler.source".equals(child.getTagName()) ||
                        "maven.compiler.target".equals(child.getTagName())) {
                        String version = child.getTextContent();
                        standards.setStyleGuide("Java " + version + " compatible");
                    }
                }
            }

            // Check for checkstyle plugin
            NodeList plugins = doc.getElementsByTagName("plugin");
            for (int i = 0; i < plugins.getLength(); i++) {
                Element plugin = (Element) plugins.item(i);
                NodeList artifactIds = plugin.getElementsByTagName("artifactId");
                for (int j = 0; j < artifactIds.getLength(); j++) {
                    String artifactId = artifactIds.item(j).getTextContent();
                    if ("maven-checkstyle-plugin".equals(artifactId)) {
                        standards.setFormattingRules("Enforced by Maven Checkstyle plugin");
                    } else if ("maven-pmd-plugin".equals(artifactId)) {
                        standards.setDocumentationRequirements("PMD static analysis enabled");
                    } else if ("spotbugs-maven-plugin".equals(artifactId)) {
                        standards.getBannedPatterns().add("Spotbugs-detected bugs");
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse pom.xml: {}", e.getMessage());
        }
    }

    private void parseCheckstyleXml(ProjectCustomization.CodingStandards standards, Path checkstyle) {
        try (FileInputStream fis = new FileInputStream(checkstyle.toFile())) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new InputStreamReader(fis, StandardCharsets.UTF_8)));
            doc.getDocumentElement().normalize();

            // Extract line length
            NodeList modules = doc.getElementsByTagName("Module");
            for (int i = 0; i < modules.getLength(); i++) {
                Element module = (Element) modules.item(i);
                String name = getAttribute(module, "name");

                if ("LineLength".equals(name)) {
                    String max = getAttribute(module, "message");
                    if (max != null) {
                        standards.setMaxLineLength(Integer.parseInt(max.replaceAll("[^0-9]", "")));
                    }
                } else if ("MethodLength".equals(name)) {
                    String max = getAttribute(module, "max");
                    if (max != null) {
                        standards.setMaxMethodLength(Integer.parseInt(max));
                    }
                } else if ("FileLength".equals(name)) {
                    String max = getAttribute(module, "max");
                    if (max != null) {
                        standards.setMaxClassLength(Integer.parseInt(max));
                    }
                }
            }

            standards.setStyleGuide("Checkstyle enforced");
        } catch (Exception e) {
            log.warn("Failed to parse checkstyle.xml: {}", e.getMessage());
        }
    }

    private String getAttribute(Element element, String attributeName) {
        if (element.hasAttribute(attributeName)) {
            return element.getAttribute(attributeName);
        }
        NodeList properties = element.getElementsByTagName("Property");
        for (int i = 0; i < properties.getLength(); i++) {
            Element prop = (Element) properties.item(i);
            if (attributeName.equals(prop.getAttribute("name"))) {
                return prop.getAttribute("value");
            }
        }
        return null;
    }

    private void parseEditorconfig(ProjectCustomization.CodingStandards standards, Path editorconfig) {
        try {
            String content = Files.readString(editorconfig);
            Pattern indentPattern = Pattern.compile("indent_style\\s*=\\s*(\\w+)");
            Pattern indentSizePattern = Pattern.compile("indent_size\\s*=\\s*(\\d+)");
            Pattern maxLinePattern = Pattern.compile("max_line_length\\s*=\\s*(\\d+)");
            Pattern endOfLinePattern = Pattern.compile("end_of_line\\s*=\\s*(\\w+)");

            Matcher indentMatcher = indentPattern.matcher(content);
            if (indentMatcher.find()) {
                String style = indentMatcher.group(1);
                standards.setFormattingRules("Indent: " + style);
            }

            Matcher sizeMatcher = indentSizePattern.matcher(content);
            if (sizeMatcher.find()) {
                standards.setFormattingRules(
                    (standards.getFormattingRules() != null ? standards.getFormattingRules() + "; " : "") +
                    "Indent size: " + sizeMatcher.group(1)
                );
            }

            Matcher lineMatcher = maxLinePattern.matcher(content);
            if (lineMatcher.find()) {
                standards.setMaxLineLength(Integer.parseInt(lineMatcher.group(1)));
            }

            Matcher eolMatcher = endOfLinePattern.matcher(content);
            if (eolMatcher.find()) {
                standards.setFormattingRules(
                    (standards.getFormattingRules() != null ? standards.getFormattingRules() + "; " : "") +
                    "Line endings: " + eolMatcher.group(1)
                );
            }
        } catch (Exception e) {
            log.warn("Failed to parse .editorconfig: {}", e.getMessage());
        }
    }

    private void parsePackageJsonForStandards(ProjectCustomization.CodingStandards standards, Path packageJson) {
        try {
            String content = Files.readString(packageJson);
            // Simple regex-based parsing for key fields
            Pattern namePattern = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"");
            Matcher nameMatcher = namePattern.matcher(content);
            if (nameMatcher.find()) {
                standards.setNamingConventions("Package name: " + nameMatcher.group(1));
            }

            // Check for TypeScript
            if (content.contains("typescript")) {
                standards.setStyleGuide("TypeScript project");
            }

            // Check for linting scripts
            if (content.contains("eslint") || content.contains("lint")) {
                standards.setFormattingRules("ESLint enforced via npm scripts");
            }
        } catch (Exception e) {
            log.warn("Failed to parse package.json: {}", e.getMessage());
        }
    }

    private void parseTsconfig(ProjectCustomization.CodingStandards standards, Path tsconfig) {
        try {
            String content = Files.readString(tsconfig);
            if (content.contains("\"strict\"")) {
                standards.setStyleGuide("TypeScript strict mode enabled");
            }
            if (content.contains("\"target\"")) {
                Pattern targetPattern = Pattern.compile("\"target\"\\s*:\\s*\"([^\"]+)\"");
                Matcher matcher = targetPattern.matcher(content);
                if (matcher.find()) {
                    standards.setStyleGuide(
                        (standards.getStyleGuide() != null ? standards.getStyleGuide() + "; " : "") +
                        "Target: " + matcher.group(1)
                    );
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse tsconfig.json: {}", e.getMessage());
        }
    }

    private void parseEslintrc(ProjectCustomization.CodingStandards standards, Path eslintRc) {
        try {
            String content = Files.readString(eslintRc);
            standards.setFormattingRules("ESLint configuration found");

            // Extract rules that are set to "error" (banned patterns)
            if (content.contains("\"rules\"")) {
                standards.setFormattingRules(standards.getFormattingRules() + " with custom rules");
            }

            // Extract parser
            if (content.contains("\"parser\"")) {
                Pattern parserPattern = Pattern.compile("\"parser\"\\s*:\\s*\"([^\"]+)\"");
                Matcher matcher = parserPattern.matcher(content);
                if (matcher.find()) {
                    standards.setFormattingRules(standards.getFormattingRules() + ", parser: " + matcher.group(1));
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse .eslintrc: {}", e.getMessage());
        }
    }

    private void parsePrettierrc(ProjectCustomization.CodingStandards standards, Path prettierRc) {
        try {
            String content = Files.readString(prettierRc);
            standards.setFormattingRules("Prettier configuration found");

            if (content.contains("printWidth")) {
                Pattern pattern = Pattern.compile("\"printWidth\"\\s*:\\s*(\\d+)");
                Matcher matcher = pattern.matcher(content);
                if (matcher.find()) {
                    standards.setMaxLineLength(Integer.parseInt(matcher.group(1)));
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse .prettierrc: {}", e.getMessage());
        }
    }

    private void parsePyprojectToml(ProjectCustomization.CodingStandards standards, Path pyproject) {
        try {
            String content = Files.readString(pyproject);
            standards.setStyleGuide("Python project with pyproject.toml");

            if (content.contains("black")) {
                standards.setFormattingRules("Black code formatter");
            }
            if (content.contains("isort")) {
                standards.setImportOrder("isort import sorting");
            }
            if (content.contains("mypy")) {
                standards.setDocumentationRequirements("mypy type checking enabled");
            }
        } catch (Exception e) {
            log.warn("Failed to parse pyproject.toml: {}", e.getMessage());
        }
    }

    private void parseFlake8(ProjectCustomization.CodingStandards standards, Path flake8) {
        try {
            String content = Files.readString(flake8);
            standards.setStyleGuide("Flake8 linting enabled");

            Pattern maxLinePattern = Pattern.compile("max-line-length\\s*=\\s*(\\d+)");
            Matcher matcher = maxLinePattern.matcher(content);
            if (matcher.find()) {
                standards.setMaxLineLength(Integer.parseInt(matcher.group(1)));
            }
        } catch (Exception e) {
            log.warn("Failed to parse .flake8: {}", e.getMessage());
        }
    }

    private void detectArchitectureRules(ProjectCustomization customization, Path repoPath) {
        ProjectCustomization.ArchitectureRules rules = customization.getArchitectureRules();

        // Detect package structure from source directories
        List<String> packageStructure = new ArrayList<>();

        // Java package structure
        Path srcMainJava = repoPath.resolve("src").resolve("main").resolve("java");
        if (Files.exists(srcMainJava)) {
            detectJavaPackageStructure(srcMainJava, packageStructure, "");
        }

        if (!packageStructure.isEmpty()) {
            rules.setPackageStructure(packageStructure);
            rules.setLayerStructure("Detected " + packageStructure.size() + " packages");
        }

        // Detect dependencies from pom.xml
        Path pomXml = repoPath.resolve("pom.xml");
        if (Files.exists(pomXml)) {
            detectDependenciesFromPom(rules, pomXml);
        }

        // Detect dependencies from package.json
        Path packageJson = repoPath.resolve("package.json");
        if (Files.exists(packageJson)) {
            detectDependenciesFromPackageJson(rules, packageJson);
        }
    }

    private void detectJavaPackageStructure(Path basePath, List<String> structure, String prefix) {
        try {
            if (!Files.isDirectory(basePath)) return;

            for (Path entry : Files.list(basePath).collect(Collectors.toList())) {
                if (Files.isDirectory(entry)) {
                    String name = entry.getFileName().toString();
                    String fullPath = prefix.isEmpty() ? name : prefix + "." + name;
                    structure.add(fullPath);
                    detectJavaPackageStructure(entry, structure, fullPath);
                }
            }
        } catch (Exception e) {
            // Ignore errors traversing directory
        }
    }

    private void detectDependenciesFromPom(ProjectCustomization.ArchitectureRules rules, Path pomXml) {
        try (FileInputStream fis = new FileInputStream(pomXml.toFile())) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new InputStreamReader(fis, StandardCharsets.UTF_8)));
            doc.getDocumentElement().normalize();

            NodeList dependencies = doc.getElementsByTagName("dependency");
            List<String> allowedDeps = new ArrayList<>();
            for (int i = 0; i < dependencies.getLength(); i++) {
                Element dep = (Element) dependencies.item(i);
                NodeList groupId = dep.getElementsByTagName("groupId");
                NodeList artifactId = dep.getElementsByTagName("artifactId");
                if (groupId.getLength() > 0 && artifactId.getLength() > 0) {
                    allowedDeps.add(groupId.item(0).getTextContent() + ":" +
                                   artifactId.item(0).getTextContent());
                }
            }
            rules.setAllowedDependencies(allowedDeps);
        } catch (Exception e) {
            log.warn("Failed to parse dependencies from pom.xml: {}", e.getMessage());
        }
    }

    private void detectDependenciesFromPackageJson(ProjectCustomization.ArchitectureRules rules, Path packageJson) {
        try {
            String content = Files.readString(packageJson);
            List<String> allowedDeps = new ArrayList<>();

            // Extract dependencies
            Pattern depsPattern = Pattern.compile("\"dependencies\"\\s*:\\s*\\{([^}]+)\\}");
            Matcher depsMatcher = depsPattern.matcher(content);
            if (depsMatcher.find()) {
                Pattern depItemPattern = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"([^\"]+)\"");
                Matcher itemMatcher = depItemPattern.matcher(depsMatcher.group(1));
                while (itemMatcher.find()) {
                    allowedDeps.add(itemMatcher.group(1));
                }
            }

            rules.setAllowedDependencies(allowedDeps);
        } catch (Exception e) {
            log.warn("Failed to parse dependencies from package.json: {}", e.getMessage());
        }
    }

    private void detectTestConfig(ProjectCustomization customization, Path repoPath) {
        ProjectCustomization.TestConfig testConfig = customization.getTestConfig();

        // Detect test framework from pom.xml
        Path pomXml = repoPath.resolve("pom.xml");
        if (Files.exists(pomXml)) {
            try {
                String content = Files.readString(pomXml);
                if (content.contains("junit-jupiter") || content.contains("junit-jupiter-api")) {
                    testConfig.setFramework("JUnit 5");
                    testConfig.getTestAnnotations().add("@Test");
                    testConfig.getTestAnnotations().add("@ExtendWith(MockitoExtension.class)");
                } else if (content.contains("junit") && content.contains("4.")) {
                    testConfig.setFramework("JUnit 4");
                    testConfig.getTestAnnotations().add("@Test");
                }
                if (content.contains("mockito")) {
                    testConfig.setMockStrategy("Mockito");
                }
                if (content.contains("assertj")) {
                    testConfig.getTestAnnotations().add("AssertJ assertions");
                }
            } catch (Exception e) {
                log.warn("Failed to parse pom.xml for test config: {}", e.getMessage());
            }
        }

        // Detect test framework from package.json
        Path packageJson = repoPath.resolve("package.json");
        if (Files.exists(packageJson)) {
            try {
                String content = Files.readString(packageJson);
                if (content.contains("jest")) {
                    testConfig.setFramework("Jest");
                } else if (content.contains("mocha")) {
                    testConfig.setFramework("Mocha");
                } else if (content.contains("vitest")) {
                    testConfig.setFramework("Vitest");
                }
                if (content.contains("ts-jest")) {
                    testConfig.setMockStrategy("ts-jest for TypeScript");
                }
            } catch (Exception e) {
                log.warn("Failed to parse package.json for test config: {}", e.getMessage());
            }
        }

        // Detect test framework from pyproject.toml or setup.py
        Path pyproject = repoPath.resolve("pyproject.toml");
        if (Files.exists(pyproject)) {
            try {
                String content = Files.readString(pyproject);
                if (content.contains("pytest")) {
                    testConfig.setFramework("pytest");
                } else if (content.contains("unittest")) {
                    testConfig.setFramework("unittest");
                }
            } catch (Exception e) {
                log.warn("Failed to parse pyproject.toml for test config: {}", e.getMessage());
            }
        }

        // Check for test directories
        if (Files.exists(repoPath.resolve("src").resolve("test").resolve("java"))) {
            testConfig.setRequireUnitTests(true);
            testConfig.setTestStructure("Maven standard: src/test/java");
        }
        if (Files.exists(repoPath.resolve("tests"))) {
            testConfig.setRequireUnitTests(true);
            testConfig.setTestStructure("tests/ directory");
        }
        if (Files.exists(repoPath.resolve("__tests__"))) {
            testConfig.setRequireUnitTests(true);
            testConfig.setTestStructure("__tests__/ directory (Jest)");
        }
    }

    private void detectCodeReviewConfig(ProjectCustomization customization, Path repoPath) {
        ProjectCustomization.CodeReviewConfig config = customization.getCodeReviewConfig();

        // Check for SpotBugs
        if (Files.exists(repoPath.resolve("spotbugs.xml"))) {
            config.getRequiredChecks().add("SpotBugs static analysis");
        }

        // Check for PMD
        if (Files.exists(repoPath.resolve("pmd.xml"))) {
            config.getRequiredChecks().add("PMD code analysis");
        }

        // Check for SonarQube
        if (Files.exists(repoPath.resolve("sonar-project.properties"))) {
            config.getRequiredChecks().add("SonarQube quality gates");
        }

        // Check for security scanning
        if (Files.exists(repoPath.resolve(".github").resolve("dependabot.yml"))) {
            config.setSecurityChecks("Dependabot dependency scanning");
        }
    }

    private void detectIgnorePatterns(ProjectCustomization customization, Path repoPath) {
        Path gitignore = repoPath.resolve(".gitignore");
        if (Files.exists(gitignore)) {
            try {
                List<String> lines = Files.readAllLines(gitignore);
                List<String> ignorePatterns = lines.stream()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .collect(Collectors.toList());
                customization.setIgnorePatterns(ignorePatterns);
            } catch (Exception e) {
                log.warn("Failed to parse .gitignore: {}", e.getMessage());
            }
        }
    }

    private void detectRepositoryInfo(ProjectCustomization customization, Path repoPath) {
        ProjectCustomization.RepositoryInfo info = customization.getRepositoryInfo();

        // Detect CI/CD pipeline
        if (Files.exists(repoPath.resolve(".github").resolve("workflows"))) {
            info.setCiCdPipeline("GitHub Actions");
        } else if (Files.exists(repoPath.resolve(".gitlab-ci.yml"))) {
            info.setCiCdPipeline("GitLab CI/CD");
        } else if (Files.exists(repoPath.resolve(".travis.yml"))) {
            info.setCiCdPipeline("Travis CI");
        } else if (Files.exists(repoPath.resolve("Jenkinsfile"))) {
            info.setCiCdPipeline("Jenkins");
        } else if (Files.exists(repoPath.resolve(".circleci").resolve("config.yml"))) {
            info.setCiCdPipeline("CircleCI");
        }

        // Detect PR template
        Path prTemplate = repoPath.resolve(".github").resolve("PULL_REQUEST_TEMPLATE.md");
        if (Files.exists(prTemplate)) {
            info.setPrTemplate("GitHub PR template");
        } else {
            prTemplate = repoPath.resolve(".github").resolve("PULL_REQUEST_TEMPLATE");
            if (Files.exists(prTemplate)) {
                info.setPrTemplate("GitHub PR template (directory)");
            }
        }
    }

    private int countPopulatedFields(ProjectCustomization customization) {
        int count = 0;
        if (customization.getProjectName() != null) count++;
        if (customization.getCodingStandards().getStyleGuide() != null) count++;
        if (customization.getCodingStandards().getFormattingRules() != null) count++;
        if (customization.getCodingStandards().getMaxLineLength() != null) count++;
        if (!customization.getCodingStandards().getBannedPatterns().isEmpty()) count++;
        if (customization.getArchitectureRules().getLayerStructure() != null) count++;
        if (!customization.getArchitectureRules().getAllowedDependencies().isEmpty()) count++;
        if (customization.getTestConfig().getFramework() != null) count++;
        if (customization.getTestConfig().getMockStrategy() != null) count++;
        if (customization.getCodeReviewConfig().getRequiredChecks() != null &&
            !customization.getCodeReviewConfig().getRequiredChecks().isEmpty()) count++;
        if (!customization.getIgnorePatterns().isEmpty()) count++;
        if (customization.getRepositoryInfo().getBuildTool() != null) count++;
        if (customization.getRepositoryInfo().getPrimaryLanguage() != null) count++;
        if (customization.getRepositoryInfo().getCiCdPipeline() != null) count++;
        return count;
    }
}
