/*
* Copyright (C) 2025 Software Consulting Dreams LLC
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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javydreamercsw.base.ai.ollama.OllamaInstallService;
import com.github.javydreamercsw.base.ai.ollama.OllamaValidationService;
import com.github.javydreamercsw.base.ai.service.AiSettingsService;
import com.github.javydreamercsw.base.audio.EntranceAnnouncerService;
import com.github.javydreamercsw.base.audio.KokoroInstallService;
import com.github.javydreamercsw.base.ui.service.NotificationService;
import com.github.javydreamercsw.management.event.inbox.AiSettingsChangeBroadcaster;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.details.DetailsVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.spring.annotation.UIScope;
import jakarta.annotation.security.RolesAllowed;
import java.io.ByteArrayInputStream;
import java.net.URI;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@PageTitle("AI Settings")
@RolesAllowed("ADMIN")
@Lazy
@UIScope
@Component
public class AiSettingsView extends VerticalLayout {

  private final AiSettingsService aiSettingsService;
  private final GameSettingService gameSettingService;
  private final NotificationService notificationService;
  private final transient AiSettingsChangeBroadcaster aiSettingsChangeBroadcaster;
  private final transient OllamaValidationService ollamaValidationService;
  private final transient OllamaInstallService ollamaInstallService;
  private final transient EntranceAnnouncerService entranceAnnouncerService;
  private final transient KokoroInstallService kokoroInstallService;

  private Checkbox aiProviderAuto;
  private NumberField aiTimeout;

  // OpenAI fields
  private Checkbox openAIEnabled;
  private TextField openAIApiUrl;
  private PasswordField openAIApiKey;
  private TextField openAIDefaultModel;
  private TextField openAIPremiumModel;
  private TextField openAIImageModel;
  private NumberField openAIMaxTokens;
  private NumberField openAITemperature;

  // Claude fields
  private Checkbox claudeEnabled;
  private TextField claudeApiUrl;
  private PasswordField claudeApiKey;
  private TextField claudeModelName;

  // Gemini fields
  private Checkbox geminiEnabled;
  private TextField geminiApiUrl;
  private PasswordField geminiApiKey;
  private TextField geminiModelName;

  @Autowired
  public AiSettingsView(
      final AiSettingsService aiSettingsService,
      final GameSettingService gameSettingService,
      final NotificationService notificationService,
      final AiSettingsChangeBroadcaster aiSettingsChangeBroadcaster,
      final OllamaValidationService ollamaValidationService,
      final OllamaInstallService ollamaInstallService,
      final EntranceAnnouncerService entranceAnnouncerService,
      final KokoroInstallService kokoroInstallService) {
    this.aiSettingsService = aiSettingsService;
    this.gameSettingService = gameSettingService;
    this.notificationService = notificationService;
    this.aiSettingsChangeBroadcaster = aiSettingsChangeBroadcaster;
    this.ollamaValidationService = ollamaValidationService;
    this.ollamaInstallService = ollamaInstallService;
    this.entranceAnnouncerService = entranceAnnouncerService;
    this.kokoroInstallService = kokoroInstallService;
    init();
  }

  private void init() {
    FormLayout commonSettingsLayout = new FormLayout();
    aiProviderAuto = new Checkbox("Auto Select Provider", aiSettingsService.isAiProviderAuto());
    aiProviderAuto.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_PROVIDER_AUTO", String.valueOf(event.getValue()));
      }
    });
    aiTimeout = new NumberField("Timeout (seconds)");
    aiTimeout.setValue((double) aiSettingsService.getAiTimeout());
    aiTimeout.addValueChangeListener(event -> {
      if (event.isFromClient() && event.getValue() != null) {
        saveSetting("AI_TIMEOUT", String.valueOf(event.getValue().intValue()));
      }
    });
    commonSettingsLayout.add(aiProviderAuto, aiTimeout);

    FormLayout openAISettingsLayout = new FormLayout();
    openAIEnabled = new Checkbox("Enabled", aiSettingsService.isOpenAIEnabled());
    openAIEnabled.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_OPENAI_ENABLED", String.valueOf(event.getValue()));
      }
    });
    openAIApiUrl = new TextField("API URL", aiSettingsService.getOpenAIApiUrl(), "");
    openAIApiUrl.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_OPENAI_API_URL", event.getValue());
      }
    });
    openAIApiKey =
        new PasswordField(
            "API KEY",
            "",
            event -> {
              if (event.isFromClient()) {
                saveSetting("AI_OPENAI_API_KEY", event.getValue());
              }
            });
    configureCredentialField(openAIApiKey, "AI_OPENAI_API_KEY");
    openAIDefaultModel =
        new TextField("Default Model", aiSettingsService.getOpenAIDefaultModel(), "");
    openAIDefaultModel.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_OPENAI_DEFAULT_MODEL", event.getValue());
      }
    });
    openAIPremiumModel =
        new TextField("Premium Model", aiSettingsService.getOpenAIPremiumModel(), "");
    openAIPremiumModel.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_OPENAI_PREMIUM_MODEL", event.getValue());
      }
    });
    openAIImageModel = new TextField("Image Model", aiSettingsService.getOpenAIImageModel(), "");
    openAIImageModel.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_OPENAI_IMAGE_MODEL", event.getValue());
      }
    });
    openAIMaxTokens = new NumberField("Max Tokens");
    openAIMaxTokens.setValue((double) aiSettingsService.getOpenAIMaxTokens());
    openAIMaxTokens.addValueChangeListener(event -> {
      if (event.isFromClient() && event.getValue() != null) {
        saveSetting("AI_OPENAI_MAX_TOKENS", String.valueOf(event.getValue().intValue()));
      }
    });
    openAITemperature = new NumberField("Temperature");
    openAITemperature.setValue((double) aiSettingsService.getOpenAITemperature());
    openAITemperature.addValueChangeListener(event -> {
      if (event.isFromClient() && event.getValue() != null) {
        saveSetting("AI_OPENAI_TEMPERATURE", String.valueOf(event.getValue()));
      }
    });
    openAISettingsLayout.add(
        openAIEnabled,
        openAIApiUrl,
        openAIApiKey,
        openAIDefaultModel,
        openAIPremiumModel,
        openAIImageModel,
        openAIMaxTokens,
        openAITemperature);

    FormLayout claudeSettingsLayout = new FormLayout();
    claudeEnabled = new Checkbox("Enabled", aiSettingsService.isClaudeEnabled());
    claudeEnabled.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_CLAUDE_ENABLED", String.valueOf(event.getValue()));
      }
    });
    claudeApiUrl = new TextField("API URL", aiSettingsService.getClaudeApiUrl(), "");
    claudeApiUrl.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_CLAUDE_API_URL", event.getValue());
      }
    });
    claudeApiKey =
        new PasswordField(
            "API KEY",
            "",
            event -> {
              if (event.isFromClient()) {
                saveSetting("AI_CLAUDE_API_KEY", event.getValue());
              }
            });
    configureCredentialField(claudeApiKey, "AI_CLAUDE_API_KEY");
    claudeModelName = new TextField("Model Name", aiSettingsService.getClaudeModelName(), "");
    claudeModelName.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_CLAUDE_MODEL_NAME", event.getValue());
      }
    });
    claudeSettingsLayout.add(claudeEnabled, claudeApiUrl, claudeApiKey, claudeModelName);

    FormLayout geminiSettingsLayout = new FormLayout();
    geminiEnabled = new Checkbox("Enabled", aiSettingsService.isGeminiEnabled());
    geminiEnabled.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_GEMINI_ENABLED", String.valueOf(event.getValue()));
      }
    });
    geminiApiUrl = new TextField("API URL", aiSettingsService.getGeminiApiUrl(), "");
    geminiApiUrl.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_GEMINI_API_URL", event.getValue());
      }
    });
    geminiApiKey =
        new PasswordField(
            "API KEY",
            "",
            event -> {
              if (event.isFromClient()) {
                saveSetting("AI_GEMINI_API_KEY", event.getValue());
              }
            });
    configureCredentialField(geminiApiKey, "AI_GEMINI_API_KEY");
    geminiModelName = new TextField("Model Name", aiSettingsService.getGeminiModelName(), "");
    geminiModelName.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_GEMINI_MODEL_NAME", event.getValue());
      }
    });
    geminiSettingsLayout.add(geminiEnabled, geminiApiUrl, geminiApiKey, geminiModelName);

    FormLayout pollinationsSettingsLayout = new FormLayout();

    Checkbox pollinationsEnabled =
        new Checkbox("Enabled", aiSettingsService.isPollinationsEnabled());
    pollinationsEnabled.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_POLLINATIONS_ENABLED", String.valueOf(event.getValue()));
      }
    });

    PasswordField pollinationsApiKey =
        new PasswordField(
            "API Key",
            "",
            event -> {
              if (event.isFromClient()) {
                saveSetting("AI_POLLINATIONS_API_KEY", event.getValue());
              }
            });

    configureCredentialField(pollinationsApiKey, "AI_POLLINATIONS_API_KEY");
    pollinationsSettingsLayout.add(pollinationsEnabled, pollinationsApiKey);

    FormLayout ollamaSettingsLayout = new FormLayout();

    // Render the SAVED value only — getOllamaBaseUrl() returns "" when unset, so an empty field
    // means unconfigured (the runtime treats it exactly that way). The fallback lives in helper
    // text and the validate button, not as fake field data.
    TextField ollamaBaseUrl = new TextField("Base URL", aiSettingsService.getOllamaBaseUrl(), "");
    ollamaBaseUrl.setId("ollama-base-url");
    ollamaBaseUrl.setPlaceholder("http://localhost:11434");
    ollamaBaseUrl.setHelperText(
        "URL of the local Ollama server; empty means Ollama is not configured."
            + " Env var OLLAMA_BASE_URL takes priority.");
    ollamaBaseUrl.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_OLLAMA_BASE_URL", event.getValue());
      }
    });

    // Same saved-value-only rule: getOllamaModel() hardcodes the llama3.2:1b fallback, which the
    // runtime applies when unset — reading the raw setting here shows empty + placeholder instead
    // of the fallback masquerading as saved data.
    TextField ollamaModel = new TextField("Model", rawSetting("AI_OLLAMA_MODEL"), "");
    ollamaModel.setId("ollama-model");
    ollamaModel.setPlaceholder("llama3.2:1b");
    ollamaModel.setHelperText(
        "Model tag to pull and use; empty falls back to llama3.2:1b at runtime."
            + " Env var OLLAMA_MODEL takes priority.");
    ollamaModel.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_OLLAMA_MODEL", event.getValue());
      }
    });

    NumberField ollamaMaxTokens = new NumberField("Max Tokens");
    ollamaMaxTokens.setId("ollama-max-tokens");
    ollamaMaxTokens.setValue((double) aiSettingsService.getOllamaMaxTokens());
    ollamaMaxTokens.setMin(1.0);
    ollamaMaxTokens.setHelperText(
        "Max output tokens. Reasoning (\"thinking\") tokens count toward this limit. "
            + "Env var OLLAMA_MAX_TOKENS takes priority.");
    ollamaMaxTokens.addValueChangeListener(event -> {
      if (event.isFromClient() && event.getValue() != null) {
        saveSetting("AI_OLLAMA_MAX_TOKENS", String.valueOf(event.getValue().intValue()));
      }
    });

    Checkbox ollamaDisableThinking =
        new Checkbox("Disable Thinking", aiSettingsService.isOllamaDisableThinking());
    ollamaDisableThinking.setId("ollama-disable-thinking");
    ollamaDisableThinking.setHelperText(
        "Appends /no_think to the system prompt (Qwen3-family hybrid models). "
            + "Stops hidden reasoning from consuming the token budget; harmless for other models. "
            + "Env var OLLAMA_DISABLE_THINKING takes priority.");
    ollamaDisableThinking.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_OLLAMA_DISABLE_THINKING", String.valueOf(event.getValue()));
      }
    });

    TextArea ollamaExtraParams =
        new TextArea(
            "Extra Request Parameters (JSON)", aiSettingsService.getOllamaExtraParams(), "");
    ollamaExtraParams.setId("ollama-extra-params");
    ollamaExtraParams.setHelperText(
        "JSON object merged into the Ollama request body; values here override the defaults above."
            + " Keys 'model' and 'messages' are reserved and ignored. UI setting only (no env"
            + " var).");
    ollamaExtraParams.addValueChangeListener(event -> {
      if (!event.isFromClient()) {
        return;
      }
      String value = event.getValue() == null ? "" : event.getValue().trim();
      ObjectMapper mapper = new ObjectMapper();
      try {
        if (!mapper.readTree(value).isObject()) {
          throw new IllegalArgumentException("Not a JSON object");
        }
        ollamaExtraParams.setInvalid(false);
        saveSetting("AI_OLLAMA_EXTRA_PARAMS", value);
      } catch (Exception e) {
        ollamaExtraParams.setInvalid(true);
        ollamaExtraParams.setErrorMessage("Not a valid JSON object");
        notificationService.showError(
            "AI_OLLAMA_EXTRA_PARAMS must be a valid JSON object — not saved");
      }
    });

    // ── Install status row ──────────────────────────────────────────────────────
    Span installedSpan = new Span("Ollama installed ✓");
    installedSpan.setId("ollama-installed-status");
    installedSpan.getStyle().setColor("var(--lumo-success-text-color)");

    Pre instructionsText = new Pre(ollamaInstallService.getPlatformInstallInstructions());

    // Forward reference captured in lambda below
    final Details[] installGuideRef = new Details[1];
    final Span[] installedSpanRef = new Span[] {installedSpan};

    Button recheckBtn = new Button("Recheck");
    recheckBtn.addClickListener(e -> {
      boolean nowInstalled = ollamaInstallService.isOllamaInstalled();
      installedSpanRef[0].setVisible(nowInstalled);
      installGuideRef[0].setVisible(!nowInstalled);
    });

    Details installGuide =
        new Details("How to install Ollama", new VerticalLayout(instructionsText, recheckBtn));
    installGuide.setId("ollama-install-guide");
    installGuideRef[0] = installGuide;

    boolean installed = ollamaInstallService.isOllamaInstalled();
    installedSpan.setVisible(installed);
    installGuide.setVisible(!installed);

    // ── Pull model row ──────────────────────────────────────────────────────────
    Button pullBtn = new Button("Pull Configured Model");
    pullBtn.setId("ollama-pull-model");

    Span pullResultSpan = new Span();
    pullResultSpan.setId("ollama-pull-result");
    pullResultSpan.getStyle().set("alignSelf", "center");

    pullBtn.addClickListener(e -> {
      UI ui = UI.getCurrent();
      String model = ollamaValidationService.model();
      pullBtn.setEnabled(false);
      pullBtn.setText("Pulling…");
      pullResultSpan.setText("");
      ollamaInstallService
          .pullModel(model)
          .thenAccept(result ->
              ui.access(() -> {
                pullBtn.setEnabled(true);
                pullBtn.setText("Pull Configured Model");
                if (result.success()) {
                  pullResultSpan.getStyle().setColor("var(--lumo-success-text-color)");
                  pullResultSpan.setText("Model pulled successfully.");
                } else {
                  pullResultSpan.getStyle().setColor("var(--lumo-error-text-color)");
                  String out = result.output();
                  pullResultSpan.setText(
                      out.length() > 300 ? out.substring(out.length() - 300) : out);
                }
              }))
          .exceptionally(ex -> {
            ui.access(() -> {
              pullBtn.setEnabled(true);
              pullBtn.setText("Pull Configured Model");
              pullResultSpan.setText("Pull interrupted.");
            });
            return null;
          });
    });

    HorizontalLayout pullRow = new HorizontalLayout(pullBtn, pullResultSpan);
    pullRow.setSpacing(true);
    pullRow.setId("ollama-pull-row");

    ollamaSettingsLayout.add(
        ollamaBaseUrl,
        ollamaModel,
        ollamaMaxTokens,
        ollamaDisableThinking,
        ollamaExtraParams,
        installedSpan,
        installGuide,
        pullRow);

    // Live connectivity check: pings the effective base URL (env var > saved setting) and
    // verifies the configured model is pulled. Reports the runtime's view of the config, so an
    // unconfigured panel can never masquerade as a working one (ATW-u383).
    Button ollamaValidate = new Button("Validate connection");
    ollamaValidate.setId("ollama-validate");
    ollamaValidate.addClickShortcut(Key.ENTER);
    Span ollamaValidateResult = new Span();
    ollamaValidateResult.setId("ollama-validate-result");
    ollamaValidate.addClickListener(event -> {
      OllamaValidationService.ValidationResult result = ollamaValidationService.validate();
      if (result.reachable()) {
        ollamaValidateResult.getStyle().setColor("var(--lumo-success-text-color)");
        notificationService.showSuccess("Ollama connection validated");
      } else {
        ollamaValidateResult.getStyle().setColor("var(--lumo-error-text-color)");
        notificationService.showError("Ollama validation failed");
      }
      ollamaValidateResult.setText(result.message());
    });
    Span validateHeader = new Span("Connection check: ");
    ollamaValidateResult.getStyle().set("alignSelf", "center");
    validateHeader.getStyle().set("alignSelf", "center");
    ollamaValidate.getStyle().set("alignSelf", "center");
    HorizontalLayout validateRow =
        new HorizontalLayout(ollamaValidate, validateHeader, ollamaValidateResult);
    validateRow.setSpacing(true);
    validateRow.setId("ollama-validate-row");
    ollamaSettingsLayout.add(validateRow);

    // ── Entrance Announcer (TTS) ─────────────────────────────────────────────
    VerticalLayout ttsSettingsLayout = new VerticalLayout();
    ttsSettingsLayout.setPadding(false);

    TextField ttsBaseUrl = new TextField("TTS Server URL");
    ttsBaseUrl.setId("tts-server-url");
    ttsBaseUrl.setPlaceholder("http://localhost:8880");
    ttsBaseUrl.setValue(rawSetting("AI_ENTRANCE_TTS_BASE_URL"));
    ttsBaseUrl.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_ENTRANCE_TTS_BASE_URL", event.getValue());
      }
    });

    TextField ttsVoice = new TextField("Voice/Model");
    ttsVoice.setId("tts-voice");
    ttsVoice.setPlaceholder("af_heart");
    String savedVoice = rawSetting("AI_ENTRANCE_TTS_VOICE");
    ttsVoice.setValue(savedVoice.isBlank() ? "af_heart" : savedVoice);
    ttsVoice.addValueChangeListener(event -> {
      if (event.isFromClient()) {
        saveSetting("AI_ENTRANCE_TTS_VOICE", event.getValue());
      }
    });

    Button ttsTest = new Button("Test");
    ttsTest.setId("tts-test");
    Span ttsTestResult = new Span();
    ttsTestResult.setId("tts-test-result");
    ttsTest.addClickListener(event -> {
      ttsTestResult.setText("Generating…");
      entranceAnnouncerService
          .generateFromText("Now entering the arena…")
          .ifPresentOrElse(
              bytes -> {
                StreamResource res =
                    new StreamResource("tts-test.mp3", () -> new ByteArrayInputStream(bytes));
                res.setContentType("audio/mpeg");
                URI uri =
                    VaadinSession.getCurrent()
                        .getResourceRegistry()
                        .registerResource(res)
                        .getResourceUri();
                getElement()
                    .executeJs(
                        "var a=new Audio($0);a.play().catch(function(e){console.warn('tts"
                            + " test:',e);});",
                        uri.toString());
                ttsTestResult.getStyle().setColor("var(--lumo-success-text-color)");
                ttsTestResult.setText("Audio playing");
                notificationService.showSuccess("TTS test succeeded");
              },
              () -> {
                ttsTestResult.getStyle().setColor("var(--lumo-error-text-color)");
                ttsTestResult.setText("No audio returned — check URL and voice");
                notificationService.showError("TTS test failed");
              });
    });
    ttsTestResult.getStyle().set("alignSelf", "center");
    ttsTest.getStyle().set("alignSelf", "center");
    HorizontalLayout ttsTestRow = new HorizontalLayout(ttsTest, ttsTestResult);
    ttsTestRow.setSpacing(true);
    ttsTestRow.setId("tts-test-row");
    // ── Kokoro Docker status ──────────────────────────────────────────────────
    Span kokoroRunningSpan = new Span("Kokoro running ✓");
    kokoroRunningSpan.setId("kokoro-running-status");
    kokoroRunningSpan.getStyle().setColor("var(--lumo-success-text-color)");

    Pre kokoroInstructionsText = new Pre(kokoroInstallService.getPlatformSetupInstructions());

    final Details[] kokoroGuideRef = new Details[1];
    final Span[] kokoroRunningRef = new Span[] {kokoroRunningSpan};

    Span kokoroActionResult = new Span();
    kokoroActionResult.setId("kokoro-action-result");
    kokoroActionResult.getStyle().set("alignSelf", "center");

    Button kokoroStartBtn = new Button("Start Kokoro");
    kokoroStartBtn.setId("kokoro-start");

    Button kokoroStopBtn = new Button("Stop Kokoro");
    kokoroStopBtn.setId("kokoro-stop");

    Button kokoroRecheckBtn = new Button("Recheck");
    kokoroRecheckBtn.setId("kokoro-recheck");

    kokoroStartBtn.addClickListener(e -> {
      UI ui = UI.getCurrent();
      kokoroStartBtn.setEnabled(false);
      kokoroStartBtn.setText("Starting…");
      kokoroActionResult.setText("");
      kokoroInstallService
          .startKokoro()
          .thenAccept(result ->
              ui.access(() -> {
                kokoroStartBtn.setEnabled(true);
                kokoroStartBtn.setText("Start Kokoro");
                if (result.success()) {
                  kokoroActionResult.getStyle().setColor("var(--lumo-success-text-color)");
                  kokoroActionResult.setText("Kokoro started.");
                  saveSetting(
                      "AI_ENTRANCE_TTS_BASE_URL",
                      "http://localhost:" + KokoroInstallService.DEFAULT_PORT);
                  ttsBaseUrl.setValue("http://localhost:" + KokoroInstallService.DEFAULT_PORT);
                  boolean running = kokoroInstallService.isKokoroRunning();
                  kokoroRunningRef[0].setVisible(running);
                  kokoroStartBtn.setVisible(!running);
                  kokoroStopBtn.setVisible(running);
                } else {
                  kokoroActionResult.getStyle().setColor("var(--lumo-error-text-color)");
                  String out = result.output();
                  kokoroActionResult.setText(
                      out.length() > 300 ? out.substring(out.length() - 300) : out);
                }
              }))
          .exceptionally(ex -> {
            ui.access(() -> {
              kokoroStartBtn.setEnabled(true);
              kokoroStartBtn.setText("Start Kokoro");
              kokoroActionResult.setText("Start interrupted.");
            });
            return null;
          });
    });

    kokoroStopBtn.addClickListener(e -> {
      UI ui = UI.getCurrent();
      kokoroStopBtn.setEnabled(false);
      kokoroStopBtn.setText("Stopping…");
      kokoroActionResult.setText("");
      kokoroInstallService
          .stopKokoro()
          .thenAccept(result ->
              ui.access(() -> {
                kokoroStopBtn.setEnabled(true);
                kokoroStopBtn.setText("Stop Kokoro");
                if (result.success()) {
                  kokoroActionResult.getStyle().setColor("var(--lumo-success-text-color)");
                  kokoroActionResult.setText("Kokoro stopped.");
                } else {
                  kokoroActionResult.getStyle().setColor("var(--lumo-error-text-color)");
                  String out = result.output();
                  kokoroActionResult.setText(
                      out.length() > 300 ? out.substring(out.length() - 300) : out);
                }
                boolean running = kokoroInstallService.isKokoroRunning();
                kokoroRunningRef[0].setVisible(running);
                kokoroStartBtn.setVisible(!running);
                kokoroStopBtn.setVisible(running);
              }))
          .exceptionally(ex -> {
            ui.access(() -> {
              kokoroStopBtn.setEnabled(true);
              kokoroStopBtn.setText("Stop Kokoro");
              kokoroActionResult.setText("Stop interrupted.");
            });
            return null;
          });
    });

    kokoroRecheckBtn.addClickListener(e -> {
      boolean dockerOk = kokoroInstallService.isDockerInstalled();
      boolean running = dockerOk && kokoroInstallService.isKokoroRunning();
      kokoroGuideRef[0].setVisible(!dockerOk);
      kokoroRunningRef[0].setVisible(running);
      kokoroStartBtn.setVisible(dockerOk && !running);
      kokoroStopBtn.setVisible(running);
    });

    Details kokoroInstallGuide =
        new Details(
            "How to set up Kokoro TTS",
            new VerticalLayout(kokoroInstructionsText, kokoroRecheckBtn));
    kokoroInstallGuide.setId("kokoro-install-guide");
    kokoroGuideRef[0] = kokoroInstallGuide;

    HorizontalLayout kokoroControlRow =
        new HorizontalLayout(kokoroStartBtn, kokoroStopBtn, kokoroActionResult);
    kokoroControlRow.setSpacing(true);
    kokoroControlRow.setId("kokoro-control-row");

    boolean dockerInstalled = kokoroInstallService.isDockerInstalled();
    boolean kokoroRunning = dockerInstalled && kokoroInstallService.isKokoroRunning();
    kokoroRunningSpan.setVisible(kokoroRunning);
    kokoroInstallGuide.setVisible(!dockerInstalled);
    kokoroStartBtn.setVisible(dockerInstalled && !kokoroRunning);
    kokoroStopBtn.setVisible(kokoroRunning);

    ttsSettingsLayout.add(
        ttsBaseUrl, ttsVoice, ttsTestRow, kokoroRunningSpan, kokoroInstallGuide, kokoroControlRow);

    // ── Collapsible sections ─────────────────────────────────────────────────
    add(
        section("Common AI Settings", "settings-section-common", true, commonSettingsLayout),
        section(
            "Pollinations Settings",
            "settings-section-pollinations",
            false,
            pollinationsSettingsLayout),
        section(
            "Ollama Settings (Local AI)", "settings-section-ollama", false, ollamaSettingsLayout),
        section("OpenAI Settings", "settings-section-openai", false, openAISettingsLayout),
        section("Claude Settings", "settings-section-claude", false, claudeSettingsLayout),
        section("Gemini Settings", "settings-section-gemini", false, geminiSettingsLayout),
        section(
            "Entrance Announcer (TTS)", "settings-section-entrance-tts", false, ttsSettingsLayout));
  }

  /** Builds a collapsible settings group. */
  private Details section(
      final String title,
      final String id,
      final boolean opened,
      final com.vaadin.flow.component.Component... content) {
    VerticalLayout layout = new VerticalLayout(content);
    layout.setPadding(false);
    layout.setSpacing(false);
    Details details = new Details(title, layout);
    details.setId(id);
    details.setOpened(opened);
    details.addThemeVariants(DetailsVariant.FILLED);
    details.setWidthFull();
    return details;
  }

  private void configureCredentialField(final PasswordField field, final String key) {
    field.setHelperText(
        "Stored keys stay hidden. Enter a universe key to replace it; blank inherits the global"
            + " key. Remove override clears the universe key — use Enabled to turn AI off.");
    Button removeOverride =
        new Button(
            "Remove override",
            event -> {
              field.clear();
              saveSetting(key, "");
            });
    field.setSuffixComponent(removeOverride);
  }

  private void saveSetting(final String key, final String value) {
    if (value == null) {
      return;
    }
    gameSettingService.save(key, value);
    notificationService.showSuccess("Setting '" + key + "' updated!");
    // Provider availability may have changed — refresh the global indicator everywhere (ATW-ftnb).
    aiSettingsChangeBroadcaster.broadcast();
  }

  /** The saved value only, no fallback — for fields where the runtime applies its own default. */
  private String rawSetting(final String key) {
    return gameSettingService.findById(key).map(gs -> gs.getValue()).orElse("");
  }
}
