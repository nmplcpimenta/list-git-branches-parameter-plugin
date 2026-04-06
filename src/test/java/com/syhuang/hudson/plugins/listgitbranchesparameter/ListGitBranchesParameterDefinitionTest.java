package com.syhuang.hudson.plugins.listgitbranchesparameter;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import hudson.model.FreeStyleProject;
import hudson.model.ParameterDefinition;
import hudson.model.ParametersDefinitionProperty;
import org.htmlunit.html.HtmlPage;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.JenkinsRule;

public class ListGitBranchesParameterDefinitionTest {

    @Rule
    public JenkinsRule j = new JenkinsRule();

    private ListGitBranchesParameterDefinition createDefinition(
            String name, String description, String label) {
        ListGitBranchesParameterDefinition def = new ListGitBranchesParameterDefinition(
                name, description,
                "https://github.com/example/repo.git", "",
                "", SortMode.NONE, SelectedValue.TOP, false,
                "PT_BRANCH", "*", ".*", "5");
        if (label != null) {
            def.setLabel(label);
        }
        return def;
    }

    @Test
    public void testDisplayLabelFallsBackToName() {
        ListGitBranchesParameterDefinition def = createDefinition("MY_PARAM", null, null);
        assertEquals("MY_PARAM", def.getDisplayLabel());
    }

    @Test
    public void testDisplayLabelFallsBackToNameWhenBlank() {
        ListGitBranchesParameterDefinition def = createDefinition("MY_PARAM", null, "  ");
        assertEquals("MY_PARAM", def.getDisplayLabel());
    }

    @Test
    public void testDisplayLabelUsesLabelWhenSet() {
        ListGitBranchesParameterDefinition def = createDefinition("MY_PARAM", null, "Choose a branch");
        assertEquals("Choose a branch", def.getDisplayLabel());
    }

    @Test
    public void testDescriptionIsOptional() {
        ListGitBranchesParameterDefinition def = createDefinition("MY_PARAM", null, "label");
        assertNull(def.getDescription());
    }

    @Test
    public void testDescriptionCanBeSet() {
        ListGitBranchesParameterDefinition def = createDefinition("MY_PARAM", "Some help text", "label");
        assertEquals("Some help text", def.getDescription());
    }

    @Test
    public void testLabelGetterSetter() {
        ListGitBranchesParameterDefinition def = createDefinition("MY_PARAM", null, null);
        assertNull(def.getLabel());
        def.setLabel("New Label");
        assertEquals("New Label", def.getLabel());
        assertEquals("New Label", def.getDisplayLabel());
    }

    @Test
    public void testConfigRoundTrip() throws Exception {
        ListGitBranchesParameterDefinition original = createDefinition(
                "BRANCH_PARAM", "Pick a branch", "Select Branch");

        FreeStyleProject project = j.createFreeStyleProject();
        project.addProperty(new ParametersDefinitionProperty(original));

        project = j.configRoundtrip(project);

        ParameterDefinition roundTripped = project
                .getProperty(ParametersDefinitionProperty.class)
                .getParameterDefinition("BRANCH_PARAM");

        assertNotNull("Parameter should survive config round-trip", roundTripped);
        ListGitBranchesParameterDefinition result = (ListGitBranchesParameterDefinition) roundTripped;
        assertEquals("BRANCH_PARAM", result.getName());
        assertEquals("Select Branch", result.getLabel());
        assertEquals("Select Branch", result.getDisplayLabel());
        assertEquals("Pick a branch", result.getDescription());
    }

    @Test
    public void testConfigRoundTripWithoutLabel() throws Exception {
        ListGitBranchesParameterDefinition original = createDefinition(
                "BRANCH_PARAM", "Pick a branch", null);

        FreeStyleProject project = j.createFreeStyleProject();
        project.addProperty(new ParametersDefinitionProperty(original));

        project = j.configRoundtrip(project);

        ParameterDefinition roundTripped = project
                .getProperty(ParametersDefinitionProperty.class)
                .getParameterDefinition("BRANCH_PARAM");

        assertNotNull(roundTripped);
        ListGitBranchesParameterDefinition result = (ListGitBranchesParameterDefinition) roundTripped;
        assertEquals("BRANCH_PARAM", result.getName());
        assertEquals("BRANCH_PARAM", result.getDisplayLabel());
    }

    @Test
    public void testXssInNameIsEscapedInBuildForm() throws Exception {
        String xssPayload = "<img src=x onerror=alert(1)>";
        ListGitBranchesParameterDefinition def = createDefinition(
                xssPayload, null, null);

        FreeStyleProject project = j.createFreeStyleProject();
        project.addProperty(new ParametersDefinitionProperty(def));

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.setThrowExceptionOnFailingStatusCode(false);
            wc.getOptions().setThrowExceptionOnScriptError(false);
            HtmlPage page = wc.getPage(project, "build?delay=0sec");
            String pageContent = page.getWebResponse().getContentAsString();
            assertThat("XSS payload in name must be escaped",
                    pageContent, not(containsString("<img src=x onerror=alert(1)>")));
            assertThat("Escaped name should be present",
                    pageContent, containsString("&lt;img src=x onerror=alert(1)&gt;"));
        }
    }

    @Test
    public void testXssInLabelIsEscapedInBuildForm() throws Exception {
        String xssPayload = "<script>alert('xss')</script>";
        ListGitBranchesParameterDefinition def = createDefinition(
                "SAFE_NAME", null, xssPayload);

        FreeStyleProject project = j.createFreeStyleProject();
        project.addProperty(new ParametersDefinitionProperty(def));

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.setThrowExceptionOnFailingStatusCode(false);
            wc.getOptions().setThrowExceptionOnScriptError(false);
            HtmlPage page = wc.getPage(project, "build?delay=0sec");
            String pageContent = page.getWebResponse().getContentAsString();
            assertThat("XSS payload in label must be escaped",
                    pageContent, not(containsString("<script>alert('xss')</script>")));
        }
    }

    @Test
    public void testLabelDisplayedInBuildForm() throws Exception {
        ListGitBranchesParameterDefinition def = createDefinition(
                "BRANCH_PARAM", null, "Choose Your Branch");

        FreeStyleProject project = j.createFreeStyleProject();
        project.addProperty(new ParametersDefinitionProperty(def));

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.setThrowExceptionOnFailingStatusCode(false);
            wc.getOptions().setThrowExceptionOnScriptError(false);
            HtmlPage page = wc.getPage(project, "build?delay=0sec");
            String pageContent = page.getWebResponse().getContentAsString();
            assertThat("Label should appear in build form",
                    pageContent, containsString("Choose Your Branch"));
        }
    }
}
