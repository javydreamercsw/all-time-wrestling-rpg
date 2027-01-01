/*
* Copyright (C) 2026 Software Consulting Dreams LLC
*
* This program is free software: you can redistribute it and/or modify
* it under the terms of the GNU General Public License as published by
* the Free Software Foundation, either version 3 of the License, or
* (at your option) any later version.
*
* This program is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
* GNU General Public License for more details.
*
* You should have received a copy of the GNU General Public License
* along with this program.  If not, see <www.gnu.org>.
*/
package com.github.javydreamercsw.management.ui.view;

import static com.github.mvysny.kaributesting.v10.HasValueUtilsKt._setValue;
import static com.github.mvysny.kaributesting.v10.LocatorJ._find;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.ai.ollama.OllamaInstallService;
import com.github.javydreamercsw.base.ai.ollama.OllamaValidationService;
import com.github.javydreamercsw.base.ai.service.AiSettingsService;
import com.github.javydreamercsw.base.audio.EntranceAnnouncerService;
import com.github.javydreamercsw.base.audio.KokoroInstallService;
import com.github.javydreamercsw.base.ui.service.NotificationService;
import com.github.javydreamercsw.management.event.inbox.AiSettingsChangeBroadcaster;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.mvysny.kaributesting.v10.LocatorJ;
import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;

class AiSettingsViewTest extends AbstractViewTest {

  @Mock private AiSettingsService aiSettingsService;
  @Mock private GameSettingService gameSettingService;
  @Mock private NotificationService notificationService;
  @Mock private OllamaValidationService ollamaValidationService;
  @Mock private OllamaInstallService ollamaInstallService;
  @Mock private KokoroInstallService kokoroInstallService;

  private AiSettingsView view;

  @BeforeEach
  void setup() {
    when(aiSettingsService.getAiTimeout()).thenReturn(30);
    when(aiSettingsService.isAiProviderAuto()).thenReturn(false);
    when(aiSettingsService.isOpenAIEnabled()).thenReturn(false);
    when(aiSettingsService.getOpenAIApiUrl()).thenReturn("");
    when(aiSettingsService.getOpenAIApiKey()).thenReturn("");
    when(aiSettingsService.getOpenAIDefaultModel()).thenReturn("");
    when(aiSettingsService.getOpenAIPremiumModel()).thenReturn("");
    when(aiSettingsService.getOpenAIImageModel()).thenReturn("");
    when(aiSettingsService.getOpenAIMaxTokens()).thenReturn(1024);
    when(aiSettingsService.getOpenAITemperature()).thenReturn(0.7f);
    when(aiSettingsService.isClaudeEnabled()).thenReturn(false);
    when(aiSettingsService.getClaudeApiUrl()).thenReturn("");
    when(aiSettingsService.getClaudeApiKey()).thenReturn("");
    when(aiSettingsService.getClaudeModelName()).thenReturn("");
    when(aiSettingsService.isGeminiEnabled()).thenReturn(false);
    when(aiSettingsService.getGeminiApiUrl()).thenReturn("");
    when(aiSettingsService.getGeminiApiKey()).thenReturn("");
    when(aiSettingsService.getGeminiModelName()).thenReturn("");
    when(aiSettingsService.isPollinationsEnabled()).thenReturn(false);
    when(aiSettingsService.getPollinationsApiKey()).thenReturn("");
    when(aiSettingsService.getOllamaBaseUrl()).thenReturn("");
    when(aiSettingsService.getOllamaModel()).thenReturn("llama3.2:1b");
    when(aiSettingsService.getOllamaMaxTokens()).thenReturn(4096);
    when(aiSettingsService.isOllamaDisableThinking()).thenReturn(false);
    when(aiSettingsService.getOllamaExtraParams()).thenReturn("{}");
    when(ollamaInstallService.isOllamaInstalled()).thenReturn(true);
    when(ollamaInstallService.getPlatformInstallInstructions()).thenReturn("brew install ollama");
    when(kokoroInstallService.isDockerInstalled()).thenReturn(true);
    when(kokoroInstallService.isKokoroRunning()).thenReturn(true);
    when(kokoroInstallService.getPlatformSetupInstructions()).thenReturn("Install Docker Desktop.");

    view =
        new AiSettingsView(
            aiSettingsService,
            gameSettingService,
            notificationService,
            Mockito.mock(AiSettingsChangeBroadcaster.class),
            ollamaValidationService,
            ollamaInstallService,
            Mockito.mock(EntranceAnnouncerService.class),
            kokoroInstallService);
    UI.getCurrent().add(view);
  }

  @Test
  @DisplayName("Should render the auto provider checkbox")
  void shouldRenderAutoProviderCheckbox() {
    Checkbox checkbox = _get(view, Checkbox.class, spec -> spec.withLabel("Auto Select Provider"));
    assertTrue(checkbox.isVisible());
  }

  // ── Collapsible sections ────────────────────────────────────────────────────

  @Test
  @DisplayName("AI settings are grouped into six collapsible sections")
  void settingsAreGroupedIntoCollapsibleSections() {
    List<Details> sections = _find(view, Details.class);
    // Karibu _find only returns visible components. The installGuide Details is hidden when
    // Ollama is installed (default stub), so the count stays at the 7 top-level provider sections.
    assertEquals(7, sections.size());
    assertEquals(
        List.of(
            "settings-section-common",
            "settings-section-pollinations",
            "settings-section-ollama",
            "settings-section-openai",
            "settings-section-claude",
            "settings-section-gemini",
            "settings-section-entrance-tts"),
        sections.stream()
            .map(Details::getId)
            .flatMap(Optional::stream)
            .collect(Collectors.toList()));
  }

  @Test
  @DisplayName("Entrance Announcer TTS section contains the expected fields")
  void ttsSection_containsExpectedFields() {
    Details tts = _get(view, Details.class, spec -> spec.withId("settings-section-entrance-tts"));
    _get(tts, TextField.class, spec -> spec.withLabel("TTS Server URL"));
    _get(tts, TextField.class, spec -> spec.withLabel("Voice/Model"));
  }

  @Test
  @DisplayName("Common section is opened by default and holds the provider controls")
  void commonSection_openedWithProviderControls() {
    Details common = _get(view, Details.class, spec -> spec.withId("settings-section-common"));
    assertTrue(common.isOpened());
    assertTrue(common.getSummaryText().contains("Common AI Settings"));
    List<Component> content = common.getContent().collect(Collectors.toList());
    assertEquals(1, content.size());
    VerticalLayout layout = (VerticalLayout) content.get(0);
    List<Class<?>> fieldTypes =
        layout.getChildren().map(Component::getClass).collect(Collectors.toList());
    assertTrue(fieldTypes.contains(FormLayout.class));
    Checkbox auto = _get(common, Checkbox.class, spec -> spec.withLabel("Auto Select Provider"));
    assertTrue(auto.isVisible());
  }

  @Test
  @DisplayName("Provider sections render collapsed by default")
  void providerSections_renderCollapsedByDefault() {
    for (String id :
        List.of(
            "settings-section-openai",
            "settings-section-claude",
            "settings-section-gemini",
            "settings-section-pollinations",
            "settings-section-ollama")) {
      Details section = _get(view, Details.class, spec -> spec.withId(id));
      assertFalse(section.isOpened(), id + " should be collapsed by default");
    }
  }

  @Test
  @DisplayName("Toggling a section changes its open state")
  void sections_toggleOpenState() {
    Details openai = _get(view, Details.class, spec -> spec.withId("settings-section-openai"));
    assertFalse(openai.isOpened());
    openai.setOpened(true);
    assertTrue(openai.isOpened());
    openai.setOpened(false);
    assertFalse(openai.isOpened());
  }

  @Test
  @DisplayName("OpenAI section contains the expected fields")
  void openAiSection_containsExpectedFields() {
    Details openai = _get(view, Details.class, spec -> spec.withId("settings-section-openai"));
    _get(openai, Checkbox.class, spec -> spec.withLabel("Enabled"));
    _get(openai, TextField.class, spec -> spec.withLabel("Default Model"));
    _get(openai, NumberField.class, spec -> spec.withLabel("Max Tokens"));
  }

  @Test
  @DisplayName("Claude section contains the expected fields")
  void claudeSection_containsExpectedFields() {
    Details claude = _get(view, Details.class, spec -> spec.withId("settings-section-claude"));
    _get(claude, Checkbox.class, spec -> spec.withLabel("Enabled"));
    _get(claude, TextField.class, spec -> spec.withLabel("Model Name"));
  }

  @Test
  @DisplayName("Gemini section contains the expected fields")
  void geminiSection_containsExpectedFields() {
    Details gemini = _get(view, Details.class, spec -> spec.withId("settings-section-gemini"));
    _get(gemini, Checkbox.class, spec -> spec.withLabel("Enabled"));
    _get(gemini, TextField.class, spec -> spec.withLabel("Model Name"));
  }

  @Test
  @DisplayName("Ollama section contains the expected fields including optional parameters")
  void ollamaSection_containsExpectedFields() {
    Details ollama = _get(view, Details.class, spec -> spec.withId("settings-section-ollama"));
    _get(ollama, TextField.class, spec -> spec.withLabel("Base URL"));
    _get(ollama, TextField.class, spec -> spec.withLabel("Model"));
    _get(ollama, NumberField.class, spec -> spec.withLabel("Max Tokens"));
    _get(ollama, Checkbox.class, spec -> spec.withLabel("Disable Thinking"));
    _get(ollama, TextArea.class, spec -> spec.withLabel("Extra Request Parameters (JSON)"));
  }

  // ── Unconfigured Ollama renders as unconfigured (ATW-u383) ─────────────────

  @Test
  @DisplayName("Unconfigured Ollama renders empty fields, not fallback values as data")
  void ollamaSection_unconfiguredFieldsRenderEmpty() {
    Details ollama = _get(view, Details.class, spec -> spec.withId("settings-section-ollama"));
    TextField model = _get(ollama, TextField.class, spec -> spec.withLabel("Model"));
    // getOllamaModel() is stubbed to return the fallback in setup(); the field must still render
    // EMPTY — the fallback belongs to the runtime, not the saved-state display.
    assertEquals("", model.getValue());
    assertEquals("llama3.2:1b", model.getPlaceholder());
  }

  @Test
  @DisplayName("Validate connection button reports the validation service result")
  void ollamaSection_validateButtonReportsResult() {
    Details ollama = _get(view, Details.class, spec -> spec.withId("settings-section-ollama"));
    Button validate = _get(ollama, Button.class, spec -> spec.withId("ollama-validate"));
    Span result = _get(ollama, Span.class, spec -> spec.withId("ollama-validate-result"));

    Mockito.when(ollamaValidationService.validate())
        .thenReturn(new OllamaValidationService.ValidationResult(false, null, "not configured"));
    LocatorJ._click(validate);

    assertEquals("not configured", result.getText());
  }

  // ── NumberField client-side edits (ATW-x6c1) ───────────────────────────────

  @Test
  @DisplayName("Clearing a NumberField from the client saves nothing and does not throw")
  void numberField_clearedFromClient_noSaveNoException() {
    NumberField timeout =
        _get(view, NumberField.class, spec -> spec.withLabel("Timeout (seconds)"));

    Mockito.clearInvocations(gameSettingService);
    _setValue(timeout, null, true); // simulate the user clearing the field

    Mockito.verifyNoInteractions(gameSettingService);
  }

  @Test
  @DisplayName("Editing a NumberField from the client saves the new value")
  void numberField_editedFromClient_savesValue() {
    NumberField timeout =
        _get(view, NumberField.class, spec -> spec.withLabel("Timeout (seconds)"));

    Mockito.clearInvocations(gameSettingService);
    _setValue(timeout, 600.0, true); // simulate a client-side edit

    Mockito.verify(gameSettingService).save("AI_TIMEOUT", "600");
  }

  @Test
  @DisplayName("API key fields never expose an inherited global credential as saved universe data")
  void apiKeyFields_doNotPrefillStoredGlobalSecret() {
    when(aiSettingsService.getGeminiApiKey()).thenReturn("global-secret");
    AiSettingsView populatedView =
        new AiSettingsView(
            aiSettingsService,
            gameSettingService,
            notificationService,
            Mockito.mock(AiSettingsChangeBroadcaster.class),
            ollamaValidationService,
            ollamaInstallService,
            Mockito.mock(EntranceAnnouncerService.class),
            kokoroInstallService);
    UI.getCurrent().add(populatedView);

    Details gemini =
        _get(populatedView, Details.class, spec -> spec.withId("settings-section-gemini"));
    PasswordField apiKey = _get(gemini, PasswordField.class, spec -> spec.withLabel("API KEY"));

    assertEquals("", apiKey.getValue());
    assertTrue(apiKey.getHelperText().contains("global"));
  }

  @Test
  @DisplayName("Remove universe override clears the credential through the service save path")
  void removeUniverseOverride_savesBlankCredential() {
    Details gemini = _get(view, Details.class, spec -> spec.withId("settings-section-gemini"));
    Button removeOverride = _get(gemini, Button.class, spec -> spec.withText("Remove override"));

    LocatorJ._click(removeOverride);

    Mockito.verify(gameSettingService).save("AI_GEMINI_API_KEY", "");
  }

  // ── Ollama install status and pull model ────────────────────────────────────

  @Test
  @DisplayName("Ollama section shows installed status span when binary is present")
  void ollamaSection_showsInstalledStatusWhenPresent() {
    // ollamaInstallService.isOllamaInstalled() returns true via @BeforeEach stub
    Details ollama = _get(view, Details.class, spec -> spec.withId("settings-section-ollama"));
    // installedSpan is visible — _get finds it
    Span status = _get(ollama, Span.class, spec -> spec.withId("ollama-installed-status"));
    assertTrue(status.isVisible());
    // installGuide is invisible — Karibu _find returns empty list for invisible components
    assertTrue(_find(ollama, Details.class, spec -> spec.withId("ollama-install-guide")).isEmpty());
  }

  @Test
  @DisplayName("Ollama section shows install guide when binary is absent")
  void ollamaSection_showsInstallGuideWhenAbsent() {
    when(ollamaInstallService.isOllamaInstalled()).thenReturn(false);
    AiSettingsView view2 =
        new AiSettingsView(
            aiSettingsService,
            gameSettingService,
            notificationService,
            Mockito.mock(AiSettingsChangeBroadcaster.class),
            ollamaValidationService,
            ollamaInstallService,
            Mockito.mock(EntranceAnnouncerService.class),
            kokoroInstallService);
    UI.getCurrent().add(view2);

    // installGuide is visible — _get finds it
    Details guide = _get(view2, Details.class, spec -> spec.withId("ollama-install-guide"));
    assertTrue(guide.isVisible());
    // installedSpan is invisible — Karibu _find returns empty list for invisible components
    assertTrue(_find(view2, Span.class, spec -> spec.withId("ollama-installed-status")).isEmpty());
  }

  @Test
  @DisplayName("Pull Configured Model button is present in the Ollama section")
  void ollamaSection_pullModelButtonExists() {
    Details ollama = _get(view, Details.class, spec -> spec.withId("settings-section-ollama"));
    Button pullBtn = _get(ollama, Button.class, spec -> spec.withId("ollama-pull-model"));

    assertEquals("Pull Configured Model", pullBtn.getText());
    assertTrue(pullBtn.isEnabled());
  }

  @Test
  @DisplayName("Clicking Pull Configured Model button disables it and shows result on completion")
  void ollamaSection_pullModelButton_showsResultOnCompletion() {
    when(ollamaValidationService.model()).thenReturn("llama3.2:1b");
    when(ollamaInstallService.pullModel("llama3.2:1b"))
        .thenReturn(
            CompletableFuture.completedFuture(
                new OllamaInstallService.PullResult(true, "pulling manifest\n...done")));

    Details ollama = _get(view, Details.class, spec -> spec.withId("settings-section-ollama"));
    Button pullBtn = _get(ollama, Button.class, spec -> spec.withId("ollama-pull-model"));
    Span pullResult = _get(ollama, Span.class, spec -> spec.withId("ollama-pull-result"));

    LocatorJ._click(pullBtn);
    // Drain pending ui.access() callbacks queued by the CompletableFuture callback
    MockVaadin.clientRoundtrip();

    assertEquals("Model pulled successfully.", pullResult.getText());
    assertTrue(pullBtn.isEnabled());
    assertEquals("Pull Configured Model", pullBtn.getText());
  }

  @Test
  void ollamaSection_pullModelButton_reEnablesWhenPullFutureFails() {
    when(ollamaValidationService.model()).thenReturn("llama3.2:1b");
    CompletableFuture<OllamaInstallService.PullResult> failedFuture = new CompletableFuture<>();
    failedFuture.completeExceptionally(new RuntimeException("simulated detach"));
    when(ollamaInstallService.pullModel("llama3.2:1b")).thenReturn(failedFuture);

    Details ollama = _get(view, Details.class, spec -> spec.withId("settings-section-ollama"));
    Button pullBtn = _get(ollama, Button.class, spec -> spec.withId("ollama-pull-model"));
    Span pullResult = _get(ollama, Span.class, spec -> spec.withId("ollama-pull-result"));

    LocatorJ._click(pullBtn);
    MockVaadin.clientRoundtrip();

    assertTrue(pullBtn.isEnabled());
    assertEquals("Pull Configured Model", pullBtn.getText());
    assertEquals("Pull interrupted.", pullResult.getText());
  }
}
