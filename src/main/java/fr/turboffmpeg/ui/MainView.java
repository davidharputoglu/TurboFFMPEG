package fr.turboffmpeg.ui;

import fr.turboffmpeg.Version;
import fr.turboffmpeg.config.AppConfig;
import fr.turboffmpeg.engine.CommandBuilder;
import fr.turboffmpeg.engine.FfmpegLocator;
import fr.turboffmpeg.engine.FfmpegTask;
import fr.turboffmpeg.engine.MediaInfo;
import fr.turboffmpeg.engine.ProbeService;
import fr.turboffmpeg.i18n.Flags;
import fr.turboffmpeg.i18n.I18n;
import fr.turboffmpeg.theme.Theme;
import fr.turboffmpeg.theme.ThemeManager;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static fr.turboffmpeg.i18n.I18n.f;
import static fr.turboffmpeg.i18n.I18n.t;

/**
 * Fenêtre principale : navigation, formulaires, thèmes, progression et journal.
 */
public final class MainView extends BorderPane {

    private enum Page { CONVERT, TRIM, AUDIO, SUBS }

    private final AppConfig config;
    private final ThemeManager themes;
    private final ExecutorService probePool = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "ffprobe-pool");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<Path, MediaInfo> probeCache = new ConcurrentHashMap<>();
    private final List<ComboBox<?>> themedCombos = new ArrayList<>();

    private FfmpegLocator.Binaries binaries;
    private Page currentPage = Page.CONVERT;
    private Theme currentTheme;
    private final Label ffmpegStatus = new Label();
    private final Label pageTitle = new Label();
    private final Label pageSubtitle = new Label();
    private final StackPane contentHolder = new StackPane();

    // Bas de fenêtre
    private final ProgressBar progressBar = new ProgressBar(0);
    private final Label progressText = new Label(t("status.ready"));
    private final Button runButton = new Button(t("bottom.run"));
    private final Button cancelButton = new Button(t("bottom.cancel"));
    private final TextArea logArea = new TextArea();
    private volatile FfmpegTask currentTask;
    private volatile boolean running;
    private volatile boolean cancelRequested;

    // Convertir
    private TextField convInput;
    private TextField convOutput;
    private ComboBox<String> convContainer;
    private ComboBox<String> convVideoCodec;
    private ComboBox<String> convAudioCodec;
    private Slider convCrf;
    private Label convCrfLabel;
    private ComboBox<String> convResolution;
    private ComboBox<String> convFps;
    private ComboBox<String> convBitrate;
    private CheckBox convSubs;
    private Label convInfo;
    private String convLastSuggestion = "";

    // Couper
    private TextField trimInput;
    private TextField trimOutput;
    private TextField trimStart;
    private TextField trimDuration;
    private CheckBox trimCopy;
    private Label trimInfo;
    private String trimLastSuggestion = "";

    // Audio
    private ComboBox<String> audioMode;
    private VBox extractBox;
    private VBox normalizeBox;
    private VBox replaceBox;
    private TextField extractInput;
    private TextField extractOutput;
    private ComboBox<String> extractFormat;
    private String extractLastSuggestion = "";
    private TextField normInput;
    private TextField normOutput;
    private Slider lufsSlider;
    private Label lufsLabel;
    private String normLastSuggestion = "";
    private TextField replaceVideo;
    private TextField replaceAudio;
    private TextField replaceOutput;
    private String replaceLastSuggestion = "";
    private Label audioInfo;

    // Sous-titres
    private ComboBox<String> subMode;
    private VBox subFileBox;
    private VBox subStreamBox;
    private TextField subVideo;
    private TextField subOutput;
    private TextField subFile;
    private ComboBox<String> subLanguage;
    private TextField subTitle;
    private ComboBox<String> subStream;
    private Label subInfo;
    private String subLastSuggestion = "";

    private static final int AUDIO_EXTRACT = 0;
    private static final int AUDIO_NORMALIZE = 1;
    private static final int AUDIO_REPLACE = 2;
    private static final int SUBS_ADD = 0;
    private static final int SUBS_BURN = 1;
    private static final int SUBS_EXTRACT = 2;
    private static final int SUBS_REMOVE = 3;

    public MainView(AppConfig config, ThemeManager themes) {
        this.config = config;
        this.themes = themes;
        getStyleClass().add("background-root");
        setNodeOrientation(I18n.isRtl(I18n.current()) ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);

        binaries = FfmpegLocator.locate(config.get("ffmpeg.path", ""));

        setLeft(buildSidebar());
        setTop(buildTopBar());
        setCenter(buildCenter());
        setBottom(buildBottomBar());

        applyTheme(themes.byId(config.get("theme", "principal")));
        showPage(Page.CONVERT);
        progressBar.setProgress(0);
        if (binaries == null) {
            setStatus(t("status.notFound"), true);
        } else {
            progressText.setText(f("status.detected", binaries.ffmpeg()));
        }
    }

    // ------------------------------------------------------------------
    // Barre latérale
    // ------------------------------------------------------------------

    private Node buildSidebar() {
        Label brand = new Label("TurboFFMPEG");
        brand.getStyleClass().add("brand");
        Label sub = new Label(t("app.subtitle"));
        sub.getStyleClass().add("brand-sub");

        ToggleGroup group = new ToggleGroup();
        VBox nav = new VBox(4,
                navButton(t("nav.convert"), Page.CONVERT, group),
                navButton(t("nav.trim"), Page.TRIM, group),
                navButton(t("nav.audio"), Page.AUDIO, group),
                navButton(t("nav.subs"), Page.SUBS, group));

        Label section = new Label(t("nav.section"));
        section.getStyleClass().add("nav-section");

        Label settingsHint = new Label(t("ffmpeg.label") + " : "
                + (binaries == null ? t("ffmpeg.missing") : binaries.ffmpeg().getFileName()));
        settingsHint.getStyleClass().add("hint");
        settingsHint.setWrapText(true);
        ffmpegStatus.setWrapText(true);
        ffmpegStatus.getStyleClass().add(binaries == null ? "status-err" : "status-ok");
        ffmpegStatus.setText(binaries == null ? t("ffmpeg.missing") : binaries.ffmpeg().toString());

        Button settings = new Button(t("ffmpeg.settings"));
        settings.getStyleClass().add("ghost");
        settings.setMaxWidth(Double.MAX_VALUE);
        settings.setOnAction(e -> openSettingsDialog());

        Button about = new Button(t("about.title"));
        about.getStyleClass().add("ghost");
        about.setMaxWidth(Double.MAX_VALUE);
        about.setOnAction(e -> openAboutDialog());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox box = new VBox(6, brand, sub, section, nav, spacer,
                new Label(t("ffmpeg.label")), ffmpegStatus, settingsHint, settings, about);
        box.getStyleClass().add("sidebar");
        return box;
    }

    private ToggleButton navButton(String text, Page page, ToggleGroup group) {
        ToggleButton b = new ToggleButton(text);
        b.getStyleClass().add("nav-button");
        b.setToggleGroup(group);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> {
            b.setSelected(true);
            showPage(page);
        });
        if (page == currentPage) {
            b.setSelected(true);
        }
        return b;
    }

    private Node buildTopBar() {
        pageTitle.getStyleClass().add("page-title");
        pageSubtitle.getStyleClass().add("page-subtitle");
        VBox titles = new VBox(2, pageTitle, pageSubtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label themeLabel = new Label(t("top.theme"));
        themeLabel.getStyleClass().add("field-label");
        ComboBox<Theme> themeBox = new ComboBox<>();
        themeBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Theme th) {
                return th == null ? "" : th.name();
            }

            @Override
            public Theme fromString(String s) {
                return null;
            }
        });
        themeBox.getItems().setAll(themes.all());
        themeBox.setValue(currentTheme == null ? themes.byId(config.get("theme", "principal")) : currentTheme);

        Button newTheme = new Button(t("top.new"));
        newTheme.getStyleClass().add("ghost");
        newTheme.setOnAction(e -> openThemeDialog());

        Button deleteTheme = new Button(t("top.delete"));
        deleteTheme.getStyleClass().add("ghost");
        deleteTheme.setOnAction(e -> {
            Theme th = themeBox.getValue();
            if (th == null || th.builtin()) {
                return;
            }
            themes.deleteCustom(th.id());
            themeBox.getItems().setAll(themes.all());
            Theme fallback = themes.byId("principal");
            themeBox.setValue(fallback);
            config.set("theme", fallback.id());
            config.save();
            applyTheme(fallback);
        });

        themeBox.setOnAction(e -> {
            Theme th = themeBox.getValue();
            if (th != null) {
                applyTheme(th);
                config.set("theme", th.id());
                config.save();
            }
        });

        HBox bar = new HBox(10, titles, spacer, themeLabel, themeBox, newTheme, deleteTheme);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("topbar");
        return bar;
    }

    private Node buildCenter() {
        ScrollPane scroll = new ScrollPane(contentHolder);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setPadding(new Insets(20, 20, 20, 20));
        contentHolder.setAlignment(Pos.TOP_LEFT);
        return scroll;
    }

    private Node buildBottomBar() {
        progressBar.setPrefWidth(280);
        progressBar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(progressBar, Priority.ALWAYS);
        progressText.getStyleClass().add("field-label");

        runButton.getStyleClass().add("primary");
        cancelButton.getStyleClass().add("danger");
        cancelButton.setDisable(true);

        Button clearLog = new Button(t("bottom.clear"));
        clearLog.getStyleClass().add("ghost");
        clearLog.setOnAction(e -> logArea.clear());

        logArea.setEditable(false);
        logArea.setPrefRowCount(5);
        logArea.getStyleClass().add("log-area");

        TitledPane logPane = new TitledPane(t("bottom.log"), logArea);
        logPane.setExpanded(false);
        logPane.getStyleClass().add("log-pane");

        runButton.setOnAction(e -> runCurrentPage());
        cancelButton.setOnAction(e -> {
            cancelRequested = true;
            FfmpegTask task = currentTask;
            if (task != null) {
                task.cancel();
            }
        });

        HBox row = new HBox(10, progressBar, progressText, runButton, cancelButton, clearLog);
        row.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(8, logPane, row);
        box.getStyleClass().add("bottom-bar");
        return box;
    }

    // ------------------------------------------------------------------
    // Navigation et pages
    // ------------------------------------------------------------------

    private void showPage(Page page) {
        currentPage = page;
        switch (page) {
            case CONVERT -> {
                pageTitle.setText(t("page.convert.title"));
                pageSubtitle.setText(t("page.convert.subtitle"));
                contentHolder.getChildren().setAll(buildConvertPage());
            }
            case TRIM -> {
                pageTitle.setText(t("page.trim.title"));
                pageSubtitle.setText(t("page.trim.subtitle"));
                contentHolder.getChildren().setAll(buildTrimPage());
            }
            case AUDIO -> {
                pageTitle.setText(t("page.audio.title"));
                pageSubtitle.setText(t("page.audio.subtitle"));
                contentHolder.getChildren().setAll(buildAudioPage());
            }
            case SUBS -> {
                pageTitle.setText(t("page.subs.title"));
                pageSubtitle.setText(t("page.subs.subtitle"));
                contentHolder.getChildren().setAll(buildSubtitlesPage());
            }
        }
    }

    // ---------- Page Convertir ----------

    private String crfText(int v) {
        String q = v <= 18 ? t("crf.q.veryHigh") : v <= 24 ? t("crf.q.balanced")
                : v <= 30 ? t("crf.q.small") : t("crf.q.low");
        return v + " (" + q + ")";
    }

    private Node buildConvertPage() {
        convInput = new TextField();
        convInput.setPromptText(t("convert.prompt.input"));
        convOutput = new TextField();
        convOutput.setPromptText(t("convert.prompt.output"));
        convContainer = new ComboBox<>();
        convContainer.getItems().setAll("mp4", "mkv", "webm", "mov", "avi", "mp3", "wav", "flac", "m4a", "gif");
        convContainer.setValue("mp4");

        convVideoCodec = new ComboBox<>();
        convVideoCodec.getItems().setAll("copy", "libx264", "libx265", "libvpx-vp9", "libaom-av1");
        convVideoCodec.setValue("libx264");
        convAudioCodec = new ComboBox<>();
        convAudioCodec.getItems().setAll("copy", "aac", "libmp3lame", "libopus", "flac", "pcm_s16le");
        convAudioCodec.setValue("aac");

        convCrf = new Slider(0, 51, 23);
        convCrf.setShowTickLabels(false);
        convCrf.setBlockIncrement(1);
        convCrf.setPrefWidth(220);
        convCrfLabel = new Label(crfText(23));
        convCrfLabel.getStyleClass().add("hint");
        convCrf.valueProperty().addListener((o, a, b) ->
                convCrfLabel.setText(crfText((int) Math.round(b.doubleValue()))));

        convResolution = new ComboBox<>();
        convResolution.getItems().setAll("auto", "3840x2160", "1920x1080", "1280x720", "854x480", "640x360");
        convResolution.setValue("auto");
        convFps = new ComboBox<>();
        convFps.getItems().setAll("auto", "24", "25", "30", "50", "60");
        convFps.setValue("auto");
        convBitrate = new ComboBox<>();
        convBitrate.getItems().setAll("128k", "192k", "256k", "320k");
        convBitrate.setValue("192k");
        convSubs = new CheckBox(t("convert.subs.copy"));
        convInfo = new Label(t("common.info.chooseFile"));
        convInfo.getStyleClass().add("info-chip");
        convInfo.setWrapText(true);
        convInfo.setMaxWidth(Double.MAX_VALUE);

        HBox inputRow = fileRow(convInput, t("common.browse"), false, file -> {
            probeAsync(file.toPath(), info -> Platform.runLater(() -> {
                convInfo.setText(describe(info));
                updateConvSuggestion();
            }), err -> Platform.runLater(() -> convInfo.setText(f("common.analysisError", err))));
            updateConvSuggestion();
        });
        HBox outputRow = fileRow(convOutput, t("common.saveAs"), true, file -> convOutput.setText(file.getAbsolutePath()));
        convContainer.setOnAction(e -> {
            onContainerChanged();
            updateConvSuggestion();
        });

        GridPane grid = formGrid();
        int r = 0;
        addRow(grid, r++, t("common.source"), inputRow);
        addRow(grid, r++, t("common.output"), outputRow);
        addRow(grid, r++, t("convert.format"), convContainer);
        addRow(grid, r++, t("convert.vcodec"), convVideoCodec);
        addRow(grid, r++, t("convert.quality"), new HBox(10, convCrf, convCrfLabel));
        addRow(grid, r++, t("convert.resolution"), convResolution);
        addRow(grid, r++, t("convert.fps"), convFps);
        addRow(grid, r++, t("convert.acodec"), convAudioCodec);
        addRow(grid, r++, t("convert.bitrate"), convBitrate);
        addRow(grid, r++, t("convert.subs"), convSubs);

        Label hint = new Label(t("convert.hint"));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        return new VBox(14, card(t("convert.title"), grid, convInfo, hint));
    }

    private void onContainerChanged() {
        String c = convContainer.getValue();
        boolean audioOnly = CommandBuilder.isAudioContainer(c);
        boolean gif = "gif".equals(c);
        convVideoCodec.setDisable(audioOnly || gif);
        convResolution.setDisable(audioOnly || gif);
        convFps.setDisable(audioOnly || gif);
        convCrf.setDisable(audioOnly || gif);
        convSubs.setDisable(audioOnly || gif);
        convAudioCodec.setDisable(gif);
        if (audioOnly) {
            List<String> codecs = new ArrayList<>(List.of("aac", "libmp3lame", "libopus", "flac", "pcm_s16le"));
            convAudioCodec.getItems().setAll(codecs);
            if ("copy".equals(convAudioCodec.getValue())) {
                convAudioCodec.setValue("aac");
            }
        } else if (!convAudioCodec.getItems().contains("copy")) {
            convAudioCodec.getItems().setAll("copy", "aac", "libmp3lame", "libopus", "flac", "pcm_s16le");
            convAudioCodec.setValue("copy");
        }
        if ("webm".equals(c) && "libx264".equals(convVideoCodec.getValue())) {
            convVideoCodec.setValue("libvpx-vp9");
            convAudioCodec.setValue("libopus");
        }
    }

    private void updateConvSuggestion() {
        String container = convContainer.getValue() == null ? "mp4" : convContainer.getValue();
        convLastSuggestion = suggest(convOutput, convLastSuggestion, convInput.getText(),
                t("suffix.convert"), container);
    }

    // ---------- Page Couper ----------

    private Node buildTrimPage() {
        trimInput = new TextField();
        trimInput.setPromptText(t("trim.prompt.input"));
        trimOutput = new TextField();
        trimOutput.setPromptText(t("convert.prompt.output"));
        trimStart = new TextField("0");
        trimStart.setPromptText(t("trim.prompt.start"));
        trimDuration = new TextField();
        trimDuration.setPromptText(t("trim.prompt.duration"));
        trimCopy = new CheckBox(t("trim.copy"));
        trimCopy.setSelected(true);
        trimInfo = new Label(t("common.info.chooseFile"));
        trimInfo.getStyleClass().add("info-chip");
        trimInfo.setWrapText(true);
        trimInfo.setMaxWidth(Double.MAX_VALUE);

        HBox inputRow = fileRow(trimInput, t("common.browse"), false, file -> {
            probeAsync(file.toPath(), info -> Platform.runLater(() -> {
                trimInfo.setText(describe(info));
                if (trimDuration.getText().isBlank() && info.durationSeconds() > 0) {
                    trimDuration.setPromptText(f("trim.prompt.total", info.durationText()));
                }
                updateTrimSuggestion();
            }), err -> Platform.runLater(() -> trimInfo.setText(f("common.analysisError", err))));
            updateTrimSuggestion();
        });
        HBox outputRow = fileRow(trimOutput, t("common.saveAs"), true, file -> trimOutput.setText(file.getAbsolutePath()));

        GridPane grid = formGrid();
        int r = 0;
        addRow(grid, r++, t("common.source"), inputRow);
        addRow(grid, r++, t("common.output"), outputRow);
        addRow(grid, r++, t("trim.start"), trimStart);
        addRow(grid, r++, t("trim.duration"), trimDuration);
        addRow(grid, r++, t("trim.mode"), trimCopy);

        Label hint = new Label(t("trim.hint"));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        return new VBox(14, card(t("trim.title"), grid, trimInfo, hint));
    }

    private void updateTrimSuggestion() {
        String ext = extension(trimInput.getText(), "mp4");
        trimLastSuggestion = suggest(trimOutput, trimLastSuggestion, trimInput.getText(), t("suffix.trim"), ext);
    }

    // ---------- Page Audio ----------

    private String lufsText(double v) {
        String usage = v <= -20 ? t("lufs.cinema") : v <= -17 ? t("lufs.web")
                : v <= -13 ? t("lufs.loud") : t("lufs.veryLoud");
        return String.format(Locale.ROOT, "%.0f LUFS (%s)", v, usage);
    }

    private Node buildAudioPage() {
        audioMode = new ComboBox<>();
        audioMode.getItems().setAll(
                t("audio.mode.extract"),
                t("audio.mode.normalize"),
                t("audio.mode.replace"));
        audioMode.getSelectionModel().select(AUDIO_EXTRACT);

        // Extraire
        extractInput = new TextField();
        extractInput.setPromptText(t("audio.prompt.extractInput"));
        extractOutput = new TextField();
        extractOutput.setPromptText(t("audio.prompt.extractOutput"));
        extractFormat = new ComboBox<>();
        extractFormat.getItems().setAll("mp3", "wav", "flac", "aac", "opus");
        extractFormat.setValue("mp3");
        extractFormat.setOnAction(e -> updateExtractSuggestion());
        extractBox = new VBox(10,
                row(t("common.source"), fileRow(extractInput, t("common.browse"), false, file -> {
                    probeAsync(file.toPath(), null, null);
                    updateExtractSuggestion();
                })),
                row(t("audio.format"), extractFormat),
                row(t("common.output"), fileRow(extractOutput, t("common.saveAs"), true,
                        file -> extractOutput.setText(file.getAbsolutePath()))));

        // Normaliser
        normInput = new TextField();
        normInput.setPromptText(t("audio.prompt.normInput"));
        normOutput = new TextField();
        normOutput.setPromptText(t("convert.prompt.output"));
        lufsSlider = new Slider(-23, -10, -16);
        lufsSlider.setPrefWidth(220);
        lufsLabel = new Label(lufsText(-16));
        lufsLabel.getStyleClass().add("hint");
        lufsSlider.valueProperty().addListener((o, a, b) -> lufsLabel.setText(lufsText(b.doubleValue())));
        normalizeBox = new VBox(10,
                row(t("common.source"), fileRow(normInput, t("common.browse"), false, file -> updateNormSuggestion())),
                row(t("audio.target"), new HBox(10, lufsSlider, lufsLabel)),
                row(t("common.output"), fileRow(normOutput, t("common.saveAs"), true,
                        file -> normOutput.setText(file.getAbsolutePath()))));

        // Remplacer
        replaceVideo = new TextField();
        replaceVideo.setPromptText(t("audio.prompt.replaceVideo"));
        replaceAudio = new TextField();
        replaceAudio.setPromptText(t("audio.prompt.replaceAudio"));
        replaceOutput = new TextField();
        replaceOutput.setPromptText(t("audio.prompt.replaceOutput"));
        replaceBox = new VBox(10,
                row(t("audio.video"), fileRow(replaceVideo, t("common.chooseVideo"), false, file -> updateReplaceSuggestion())),
                row(t("audio.newAudio"), fileRow(replaceAudio, t("common.chooseAudio"), false, file -> {
                })),
                row(t("common.output"), fileRow(replaceOutput, t("common.saveAs"), true,
                        file -> replaceOutput.setText(file.getAbsolutePath()))));

        audioInfo = new Label(t("audio.info.idle"));
        audioInfo.getStyleClass().add("info-chip");
        audioInfo.setWrapText(true);
        audioInfo.setMaxWidth(Double.MAX_VALUE);

        VBox modeBox = new VBox(10, row(t("audio.action"), audioMode), extractBox, normalizeBox, replaceBox, audioInfo);
        audioMode.setOnAction(e -> onAudioModeChanged());
        onAudioModeChanged();

        return new VBox(14, card(t("audio.title"), modeBox));
    }

    private void onAudioModeChanged() {
        int mode = audioMode.getSelectionModel().getSelectedIndex();
        show(extractBox, mode == AUDIO_EXTRACT);
        show(normalizeBox, mode == AUDIO_NORMALIZE);
        show(replaceBox, mode == AUDIO_REPLACE);
        if (mode == AUDIO_REPLACE) {
            audioInfo.setText(t("audio.info.replace"));
        } else if (mode == AUDIO_NORMALIZE) {
            audioInfo.setText(t("audio.info.normalize"));
        } else {
            audioInfo.setText(t("audio.info.extract"));
        }
    }

    private void updateExtractSuggestion() {
        String fmt = extractFormat.getValue() == null ? "mp3" : extractFormat.getValue();
        extractLastSuggestion = suggest(extractOutput, extractLastSuggestion, extractInput.getText(),
                t("suffix.audio"), fmt);
    }

    private void updateNormSuggestion() {
        String ext = extension(normInput.getText(), "mp4");
        normLastSuggestion = suggest(normOutput, normLastSuggestion, normInput.getText(), t("suffix.normalize"), ext);
    }

    private void updateReplaceSuggestion() {
        String ext = extension(replaceVideo.getText(), "mp4");
        replaceLastSuggestion = suggest(replaceOutput, replaceLastSuggestion, replaceVideo.getText(),
                t("suffix.replace"), ext);
    }

    // ---------- Page Sous-titres ----------

    private Node buildSubtitlesPage() {
        subMode = new ComboBox<>();
        subMode.getItems().setAll(
                t("subs.mode.add"),
                t("subs.mode.burn"),
                t("subs.mode.extract"),
                t("subs.mode.remove"));
        subMode.getSelectionModel().select(SUBS_ADD);

        subVideo = new TextField();
        subVideo.setPromptText(t("subs.prompt.video"));
        subOutput = new TextField();
        subOutput.setPromptText(t("subs.prompt.output"));
        subFile = new TextField();
        subFile.setPromptText(t("subs.prompt.file"));
        subLanguage = new ComboBox<>();
        subLanguage.getItems().setAll("", "fra", "eng", "spa", "deu", "ita", "por", "nld", "ara", "jpn", "tur");
        subLanguage.setValue("fra");
        subLanguage.setEditable(true);
        subTitle = new TextField();
        subTitle.setPromptText(t("subs.prompt.title"));
        subStream = new ComboBox<>();
        subStream.setPromptText(t("subs.streamPrompt"));
        subInfo = new Label(t("common.info.chooseVideo"));
        subInfo.getStyleClass().add("info-chip");
        subInfo.setWrapText(true);
        subInfo.setMaxWidth(Double.MAX_VALUE);

        HBox videoRow = fileRow(subVideo, t("common.chooseVideo"), false, file -> {
            probeAsync(file.toPath(), info -> Platform.runLater(() -> {
                subInfo.setText(describe(info));
                subStream.getItems().clear();
                int n = 0;
                for (MediaInfo.Stream s : info.subtitles()) {
                    String label = f("subs.trackLabel", n + 1, s.codec())
                            + (s.language().isBlank() ? "" : " [" + s.language() + "]")
                            + (s.title().isBlank() ? "" : " " + s.title());
                    subStream.getItems().add(label);
                    n++;
                }
                if (!subStream.getItems().isEmpty()) {
                    subStream.getSelectionModel().selectLast();
                } else if (subMode.getSelectionModel().getSelectedIndex() == SUBS_EXTRACT) {
                    subInfo.setText(describe(info) + " | " + t("subs.noStreams"));
                }
                updateSubSuggestion();
            }), err -> Platform.runLater(() -> {
                subInfo.setText(f("common.analysisError", err));
                updateSubSuggestion();
            }));
            updateSubSuggestion();
        });
        HBox outputRow = fileRow(subOutput, t("common.saveAs"), true, file -> subOutput.setText(file.getAbsolutePath()));
        HBox subFileRow = fileRow(subFile, t("subs.choose"), false, file -> subFile.setText(file.getAbsolutePath()));

        subFileBox = new VBox(10,
                row(t("subs.file"), subFileRow),
                row(t("subs.lang"), subLanguage),
                row(t("subs.trackTitle"), subTitle));
        subStreamBox = new VBox(10, row(t("subs.stream"), subStream));

        VBox modeBox = new VBox(10,
                row(t("subs.action"), subMode),
                row(t("subs.prompt.video"), videoRow),
                subFileBox,
                subStreamBox,
                row(t("common.output"), outputRow),
                subInfo);

        subMode.setOnAction(e -> {
            onSubModeChanged();
            updateSubSuggestion();
        });
        onSubModeChanged();

        Label hint = new Label(t("subs.hint"));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        return new VBox(14, card(t("subs.title"), modeBox, hint));
    }

    private void onSubModeChanged() {
        int mode = subMode.getSelectionModel().getSelectedIndex();
        show(subFileBox, mode == SUBS_ADD || mode == SUBS_BURN);
        show(subStreamBox, mode == SUBS_EXTRACT);
        if (mode == SUBS_EXTRACT) {
            subOutput.setPromptText(t("subs.prompt.outputExtract"));
        } else if (mode == SUBS_REMOVE) {
            subOutput.setPromptText(t("subs.prompt.outputRemove"));
        } else {
            subOutput.setPromptText(t("subs.prompt.output"));
        }
        if (mode == SUBS_REMOVE && subVideo != null && subVideo.getText() != null && !subVideo.getText().isBlank()) {
            updateSubSuggestion();
        }
    }

    private void updateSubSuggestion() {
        if (subMode == null || subOutput == null || subVideo == null) {
            return;
        }
        int mode = subMode.getSelectionModel().getSelectedIndex();
        String input = subVideo.getText();
        String ext;
        String suffix;
        if (mode == SUBS_EXTRACT) {
            ext = "srt";
            suffix = t("suffix.subs");
        } else if (mode == SUBS_REMOVE) {
            ext = extension(input, "mp4");
            suffix = t("suffix.remove");
        } else {
            ext = extension(input, "mp4");
            suffix = mode == SUBS_BURN ? t("suffix.burn") : t("suffix.subs");
        }
        subLastSuggestion = suggest(subOutput, subLastSuggestion, input, suffix, ext);
    }

    // ------------------------------------------------------------------
    // Exécution
    // ------------------------------------------------------------------

    private void runCurrentPage() {
        if (running) {
            return;
        }
        if (binaries == null) {
            setStatus(t("status.notFoundShort"), true);
            return;
        }
        switch (currentPage) {
            case CONVERT -> runConvert();
            case TRIM -> runTrim();
            case AUDIO -> runAudio();
            case SUBS -> runSubtitles();
        }
    }

    private void runConvert() {
        Path input = filePath(convInput.getText(), t("common.source"));
        if (input == null) {
            return;
        }
        Path output = outputPath(convOutput.getText());
        if (output == null) {
            return;
        }
        String container = convContainer.getValue();
        int crf = (int) Math.round(convCrf.getValue());
        startJob(input, output, () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                input, output, container, convVideoCodec.getValue(), convAudioCodec.getValue(), crf,
                convResolution.getValue(), convFps.getValue(), convBitrate.getValue(), convSubs.isSelected())));
    }

    private void runTrim() {
        Path input = filePath(trimInput.getText(), t("common.source"));
        if (input == null) {
            return;
        }
        Path output = outputPath(trimOutput.getText());
        if (output == null) {
            return;
        }
        String start = trimStart.getText();
        String duration = trimDuration.getText();
        if ((start == null || start.isBlank()) && (duration == null || duration.isBlank())) {
            setStatus(t("error.noStartDuration"), true);
            return;
        }
        startJob(input, output, () -> CommandBuilder.trim(new CommandBuilder.TrimSpec(
                input, output, start, duration, trimCopy.isSelected())));
    }

    private void runAudio() {
        int mode = audioMode.getSelectionModel().getSelectedIndex();
        if (mode == AUDIO_EXTRACT) {
            Path input = filePath(extractInput.getText(), t("common.source"));
            if (input == null) {
                return;
            }
            Path output = outputPath(extractOutput.getText());
            if (output == null) {
                return;
            }
            String format = extractFormat.getValue();
            startJob(input, output, () -> CommandBuilder.extractAudio(input, output, format));
        } else if (mode == AUDIO_NORMALIZE) {
            Path input = filePath(normInput.getText(), t("common.source"));
            if (input == null) {
                return;
            }
            Path output = outputPath(normOutput.getText());
            if (output == null) {
                return;
            }
            double lufs = Math.round(lufsSlider.getValue());
            startJob(input, output, () -> CommandBuilder.normalizeAudio(input, output, lufs));
        } else {
            Path video = filePath(replaceVideo.getText(), t("audio.video"));
            if (video == null) {
                return;
            }
            Path audio = filePath(replaceAudio.getText(), t("audio.newAudio"));
            if (audio == null) {
                return;
            }
            Path output = outputPath(replaceOutput.getText());
            if (output == null) {
                return;
            }
            startJob(video, output, () -> CommandBuilder.replaceAudio(video, audio, output));
        }
    }

    private void runSubtitles() {
        int mode = subMode.getSelectionModel().getSelectedIndex();
        Path video = filePath(subVideo.getText(), t("subs.prompt.video"));
        if (video == null) {
            return;
        }
        Path output = outputPath(subOutput.getText());
        if (output == null) {
            return;
        }
        if (mode == SUBS_ADD || mode == SUBS_BURN) {
            Path subs = filePath(subFile.getText(), t("subs.file"));
            if (subs == null) {
                return;
            }
            if (!CommandBuilder.isTextSubtitle(subs.getFileName().toString())) {
                setStatus(t("error.subsType"), true);
                return;
            }
            boolean burn = mode == SUBS_BURN;
            boolean mp4 = output.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp4");
            String lang = subLanguage.getEditor().getText();
            String title = subTitle.getText();
            startJob(video, output, () -> CommandBuilder.addSubtitles(video, subs, output, lang, title, burn, mp4));
        } else if (mode == SUBS_EXTRACT) {
            int index = subStream.getSelectionModel().getSelectedIndex();
            if (index < 0) {
                setStatus(t("error.noSubStream"), true);
                return;
            }
            startJob(video, output, () -> CommandBuilder.extractSubtitles(video, index, output));
        } else {
            startJob(video, output, () -> CommandBuilder.removeSubtitles(video, output));
        }
    }

    private Path filePath(String text, String label) {
        if (text == null || text.isBlank()) {
            setStatus(f("error.needInput", label), true);
            return null;
        }
        Path p = Path.of(text.trim()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(p)) {
            setStatus(f("error.notFound", p), true);
            return null;
        }
        return p;
    }

    private Path outputPath(String text) {
        if (text == null || text.isBlank()) {
            setStatus(t("error.needOutput"), true);
            return null;
        }
        Path p = Path.of(text.trim()).toAbsolutePath().normalize();
        if (Files.isDirectory(p)) {
            setStatus(f("error.outputDir", p), true);
            return null;
        }
        if (p.getParent() != null && !Files.isDirectory(p.getParent())) {
            setStatus(f("error.outputParent", p.getParent()), true);
            return null;
        }
        return p;
    }

    private void startJob(Path input, Path output, Supplier<List<String>> commandSupplier) {
        if (input.equals(output)) {
            setStatus(t("error.sameFile"), true);
            return;
        }
        List<String> args;
        try {
            args = commandSupplier.get();
        } catch (IllegalArgumentException e) {
            setStatus(e.getMessage(), true);
            return;
        }

        running = true;
        cancelRequested = false;
        currentTask = null;
        runButton.setDisable(true);
        cancelButton.setDisable(false);
        progressBar.setProgress(0);
        progressText.setText(t("status.starting"));
        logArea.clear();

        FfmpegLocator.Binaries bin = binaries;
        Thread worker = new Thread(() -> {
            try {
                double duration = 0;
                MediaInfo info = probeCache.get(input);
                if (info == null && bin.ffprobe() != null) {
                    try {
                        info = ProbeService.probe(bin.ffprobe(), input);
                        probeCache.put(input, info);
                    } catch (Exception ignored) {
                        // Durée inconnue : la progression restera indéterminée.
                    }
                }
                if (info != null) {
                    duration = info.durationSeconds();
                }
                List<String> full = FfmpegTask.withGlobalArgs(bin.ffmpeg(), args);
                Platform.runLater(() -> appendLog("$ " + FfmpegTask.render(full)));

                FfmpegTask task = new FfmpegTask(bin.ffmpeg(), args, duration, new ProgressListenerUi());
                currentTask = task;
                if (cancelRequested) {
                    task.cancel();
                }
                FfmpegTask.Result result = task.run();
                Platform.runLater(() -> finishJob(result, output));
            } catch (Exception e) {
                Platform.runLater(() -> {
                    running = false;
                    runButton.setDisable(false);
                    cancelButton.setDisable(true);
                    setStatus(f("status.error", e.getMessage()), true);
                });
            }
        }, "ffmpeg-job");
        worker.setDaemon(true);
        worker.start();
    }

    private final class ProgressListenerUi implements fr.turboffmpeg.engine.ProgressListener {
        @Override
        public void onProgress(double fraction, long outMicros) {
            String time = formatDuration(outMicros / 1_000_000.0);
            Platform.runLater(() -> {
                if (fraction >= 0) {
                    progressBar.setProgress(fraction);
                    progressText.setText(f("status.running", Math.round(fraction * 100), time));
                } else {
                    progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
                    progressText.setText(f("status.runningUnknown", time));
                }
            });
        }

        @Override
        public void onLog(String line) {
            Platform.runLater(() -> appendLog(line));
        }
    }

    private void finishJob(FfmpegTask.Result result, Path output) {
        running = false;
        currentTask = null;
        runButton.setDisable(false);
        cancelButton.setDisable(true);
        progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
        if (result.cancelled()) {
            progressBar.setProgress(0);
            progressText.setText(t("status.cancelled"));
            appendLog(t("status.taskCancelled"));
        } else if (result.success()) {
            progressBar.setProgress(1);
            progressText.setText(f("status.done", output.getFileName()));
            appendLog(f("status.done", output));
        } else {
            progressBar.setProgress(0);
            progressText.setText(f("status.failed", result.exitCode()));
            appendLog(f("status.failed", result.exitCode()));
            if (result.errorSummary() != null && !result.errorSummary().isBlank()) {
                appendLog(result.errorSummary());
            }
        }
    }

    private void appendLog(String line) {
        logArea.appendText(line + "\n");
    }

    private void setStatus(String message, boolean error) {
        progressText.setText(message);
        progressBar.setProgress(0);
        progressText.getStyleClass().removeAll("status-ok", "status-err");
        progressText.getStyleClass().add(error ? "status-err" : "status-ok");
        appendLog(message);
    }

    // ------------------------------------------------------------------
    // Thèmes et réglages
    // ------------------------------------------------------------------

    private void applyTheme(Theme theme) {
        currentTheme = theme;
        setStyle(theme.rootStyle());
        for (ComboBox<?> cb : themedCombos) {
            cb.setStyle(theme.rootStyle());
        }
    }

    private void openThemeDialog() {
        Theme base = currentTheme == null ? themes.byId("principal") : currentTheme;
        Dialog<Theme> dialog = new Dialog<>();
        dialog.setTitle(t("theme.dialog.title"));
        dialog.setHeaderText(t("theme.dialog.header"));
        ButtonType okType = new ButtonType(t("theme.dialog.save"), ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okType, ButtonType.CANCEL);
        dialog.setOnShown(ev -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().getStylesheets().add(
                        getClass().getResource("/app.css").toExternalForm());
            }
            dialog.getDialogPane().setStyle(base.rootStyle());
            dialog.getDialogPane().setNodeOrientation(I18n.isRtl(I18n.current())
                    ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
        });

        TextField name = new TextField(base.builtin() ? t("theme.defaultName") : base.name());
        ColorPicker bg = new ColorPicker(Color.web(base.bg()));
        ColorPicker surface = new ColorPicker(Color.web(base.surface()));
        ColorPicker text = new ColorPicker(Color.web(base.text()));
        ColorPicker accent = new ColorPicker(Color.web(base.accent()));

        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(10);
        g.setPadding(new Insets(14));
        int r = 0;
        g.add(label(t("theme.dialog.name")), 0, r);
        g.add(name, 1, r++);
        g.add(label(t("theme.dialog.bg")), 0, r);
        g.add(bg, 1, r++);
        g.add(label(t("theme.dialog.surface")), 0, r);
        g.add(surface, 1, r++);
        g.add(label(t("theme.dialog.text")), 0, r);
        g.add(text, 1, r++);
        g.add(label(t("theme.dialog.accent")), 0, r);
        g.add(accent, 1, r++);
        dialog.getDialogPane().setContent(g);

        Node okButton = dialog.getDialogPane().lookupButton(okType);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            if (name.getText() == null || name.getText().isBlank()) {
                ev.consume();
                name.requestFocus();
            }
        });

        dialog.setResultConverter(bt -> {
            if (bt != okType) {
                return null;
            }
            String bgHex = toHex(bg.getValue());
            String surfaceHex = toHex(surface.getValue());
            String textHex = toHex(text.getValue());
            String accentHex = toHex(accent.getValue());
            boolean darkBg = luminance(bg.getValue()) < 0.45;
            String surfaceAlt = toHex(mix(surface.getValue(), darkBg ? Color.WHITE : Color.BLACK, 0.08));
            String border = toHex(mix(surface.getValue(), text.getValue(), 0.18));
            String muted = toHex(mix(text.getValue(), bg.getValue(), 0.45));
            String accentText = luminance(accent.getValue()) > 0.6 ? "#111827" : "#FFFFFF";
            return new Theme("", name.getText().trim(), false, bgHex, surfaceHex, surfaceAlt, border,
                    textHex, muted, accentHex, accentText, "#DC2626", "#16A34A");
        });

        dialog.showAndWait().ifPresent(th -> {
            try {
                Theme saved = themes.saveCustom(th);
                Theme theme = themes.byId(saved.id());
                applyTheme(theme);
                config.set("theme", theme.id());
                config.save();
                setTop(buildTopBar());
            } catch (IllegalStateException e) {
                setStatus(f("error.themeSave", e.getMessage()), true);
            }
        });
    }

    private void openSettingsDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(t("settings.title"));
        dialog.setHeaderText(t("settings.ffmpeg.header"));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Theme base = currentTheme == null ? themes.byId("principal") : currentTheme;
        dialog.setOnShown(ev -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().getStylesheets().add(
                        getClass().getResource("/app.css").toExternalForm());
            }
            dialog.getDialogPane().setStyle(base.rootStyle());
            dialog.getDialogPane().setNodeOrientation(I18n.isRtl(I18n.current())
                    ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
        });

        TextField pathField = new TextField(config.get("ffmpeg.path", ""));
        pathField.setPromptText(t("settings.ffmpeg.prompt"));
        pathField.setPrefWidth(480);

        ComboBox<String> langBox = new ComboBox<>();
        langBox.getItems().setAll(I18n.LANGUAGES);
        langBox.setCellFactory(lv -> languageCell());
        langBox.setButtonCell(languageCell());
        langBox.setValue(I18n.current());
        langBox.setPrefWidth(280);

        String modeText = config.isPortable() ? t("mode.portable") : t("mode.installed");
        VBox box = new VBox(10,
                label(t("ffmpeg.label") + " - " + t("settings.ffmpeg.path")),
                pathField,
                label(t("settings.ffmpeg.hint")),
                label(t("settings.language")),
                langBox,
                label(t("settings.languageNote")),
                label(f("settings.mode", modeText)));
        box.setPadding(new Insets(14));
        dialog.getDialogPane().setContent(box);

        dialog.showAndWait();
        if (dialog.getResult() != null) {
            String path = pathField.getText() == null ? "" : pathField.getText().trim();
            config.set("ffmpeg.path", path);
            String language = langBox.getValue();
            if (language != null) {
                config.set("language", language);
            }
            config.save();
            binaries = FfmpegLocator.locate(path);
            refreshSidebarFfmpeg();
        }
    }

    private void openAboutDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(t("about.title"));
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.OK);
        Theme base = currentTheme == null ? themes.byId("principal") : currentTheme;
        dialog.setOnShown(ev -> {
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().getStylesheets().add(
                        getClass().getResource("/app.css").toExternalForm());
            }
            dialog.getDialogPane().setStyle(base.rootStyle());
            dialog.getDialogPane().setNodeOrientation(I18n.isRtl(I18n.current())
                    ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
        });

        Label brandLabel = new Label("TurboFFMPEG");
        brandLabel.getStyleClass().add("brand");
        Label versionLabel = new Label("Version " + Version.CURRENT);
        versionLabel.getStyleClass().add("field-label");
        Label authorLabel = new Label("David HARPUTOGLU");
        authorLabel.setStyle("-fx-font-weight: bold;");
        Label emailLabel = new Label("kasparof57@gmail.com");
        Label aiLabel = new Label(t("about.ai"));
        Label copyrightLabel = new Label(t("about.copyright"));
        copyrightLabel.getStyleClass().add("hint");

        Label warningLabel = new Label(t("about.warning"));
        warningLabel.setWrapText(true);
        warningLabel.setMaxWidth(340);

        Hyperlink licenseLink = new Hyperlink("GNU AGPL-3.0");
        licenseLink.getStyleClass().add("license-link");
        licenseLink.setOnAction(e -> LegalLinks.openLicense());

        Label ffmpegLabel = new Label(t("about.ffmpeg"));
        ffmpegLabel.getStyleClass().add("hint");
        ffmpegLabel.setWrapText(true);
        ffmpegLabel.setMaxWidth(340);

        Hyperlink sourceLink = new Hyperlink(t("about.source"));
        sourceLink.getStyleClass().add("license-link");
        sourceLink.setOnAction(e -> LegalLinks.openSource());

        VBox box = new VBox(6, brandLabel, versionLabel, new Separator(),
                authorLabel, emailLabel, aiLabel, copyrightLabel, new Separator(),
                warningLabel, licenseLink, ffmpegLabel, sourceLink);
        box.setPadding(new Insets(18, 26, 18, 26));
        dialog.getDialogPane().setContent(box);
        dialog.showAndWait();
    }

    private ListCell<String> languageCell() {
        return new ListCell<>() {
            private final ImageView flagView = new ImageView();

            @Override
            protected void updateItem(String code, boolean empty) {
                super.updateItem(code, empty);
                if (empty || code == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                setText(I18n.languageName(code));
                Image flag = Flags.get(code);
                if (flag != null) {
                    flagView.setImage(flag);
                    flagView.setFitWidth(20);
                    flagView.setFitHeight(15);
                    flagView.setPreserveRatio(true);
                    flagView.setSmooth(true);
                    setGraphic(flagView);
                } else {
                    setGraphic(null);
                }
            }
        };
    }

    private void refreshSidebarFfmpeg() {
        setLeft(buildSidebar());
        if (binaries == null) {
            setStatus(t("status.notFound"), true);
        } else {
            setStatus(f("status.detected", binaries.ffmpeg()), false);
        }
    }

    // ------------------------------------------------------------------
    // Analyse et aide
    // ------------------------------------------------------------------

    private void probeAsync(Path file, Consumer<MediaInfo> onOk, Consumer<String> onError) {
        probePool.submit(() -> {
            try {
                MediaInfo info = ProbeService.probe(binaries == null ? null : binaries.ffprobe(), file);
                probeCache.put(file, info);
                if (onOk != null) {
                    onOk.accept(info);
                }
            } catch (Exception e) {
                if (onError != null) {
                    onError.accept(e.getMessage() == null ? e.toString() : e.getMessage());
                }
            }
        });
    }

    private String describe(MediaInfo info) {
        StringBuilder sb = new StringBuilder();
        sb.append(f("info.duration", info.durationText()));
        MediaInfo.Stream v = info.firstVideo().orElse(null);
        if (v != null) {
            sb.append(" | ").append(f("info.video", v.codec(), v.width(), v.height()));
        }
        if (!info.audios().isEmpty()) {
            sb.append(" | ").append(f("info.audioTracks", info.audios().size()));
            MediaInfo.Stream a = info.audios().get(0);
            sb.append(" (").append(a.codec());
            if (a.channels() > 0) {
                sb.append(", ").append(f("info.channels", a.channels()));
            }
            sb.append(')');
        }
        if (!info.subtitles().isEmpty()) {
            sb.append(" | ").append(f("info.subTracks", info.subtitles().size()));
        }
        if (info.streams().isEmpty()) {
            sb.append(" | ").append(t("info.noStreams"));
        }
        return sb.toString();
    }

    private HBox fileRow(TextField field, String buttonText, boolean saveDialog, Consumer<File> onChosen) {
        Button browse = new Button(buttonText);
        browse.getStyleClass().add("ghost");
        browse.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(saveDialog ? t("chooser.save") : t("chooser.open"));
            if (saveDialog) {
                String current = field.getText();
                if (current != null && !current.isBlank()) {
                    Path p = Path.of(current);
                    if (p.getFileName() != null) {
                        chooser.setInitialFileName(p.getFileName().toString());
                    }
                    if (p.getParent() != null && Files.isDirectory(p.getParent())) {
                        chooser.setInitialDirectory(p.getParent().toFile());
                    }
                }
            } else {
                chooser.getExtensionFilters().addAll(
                        new FileChooser.ExtensionFilter(t("filter.media"),
                                "*.mp4", "*.mkv", "*.mov", "*.avi", "*.webm", "*.flv", "*.ts", "*.m4v",
                                "*.mp3", "*.wav", "*.flac", "*.aac", "*.m4a", "*.ogg", "*.opus", "*.srt", "*.ass", "*.vtt"),
                        new FileChooser.ExtensionFilter(t("filter.all"), "*.*"));
            }
            File chosen = saveDialog ? chooser.showSaveDialog(getScene().getWindow())
                    : chooser.showOpenDialog(getScene().getWindow());
            if (chosen != null) {
                field.setText(chosen.getAbsolutePath());
                onChosen.accept(chosen);
            }
        });
        HBox.setHgrow(field, Priority.ALWAYS);
        HBox row = new HBox(8, field, browse);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox row(String labelText, Node control) {
        Label l = new Label(labelText);
        l.getStyleClass().add("field-label");
        l.setMinWidth(160);
        l.setPrefWidth(160);
        HBox.setHgrow(control, Priority.ALWAYS);
        if (control instanceof Region reg) {
            reg.setMaxWidth(Double.MAX_VALUE);
        }
        HBox r = new HBox(12, l, control);
        r.setAlignment(Pos.CENTER_LEFT);
        return r;
    }

    private GridPane formGrid() {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(10);
        return g;
    }

    private void addRow(GridPane grid, int rowIndex, String labelText, Node control) {
        Label l = new Label(labelText);
        l.getStyleClass().add("field-label");
        l.setMinWidth(160);
        l.setPrefWidth(160);
        GridPane.setHgrow(control, Priority.ALWAYS);
        if (control instanceof Region reg) {
            reg.setMaxWidth(Double.MAX_VALUE);
        }
        grid.add(l, 0, rowIndex);
        grid.add(control, 1, rowIndex);
        if (control instanceof ComboBox<?> cb) {
            themedCombos.add(cb);
            cb.setMaxWidth(Double.MAX_VALUE);
        }
    }

    private VBox card(String title, Node... children) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("section-title");
        VBox box = new VBox(12);
        box.getStyleClass().add("card");
        box.getChildren().add(titleLabel);
        box.getChildren().addAll(children);
        return box;
    }

    private static Label label(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    private static void show(Node node, boolean visible) {
        if (node != null) {
            node.setVisible(visible);
            node.setManaged(visible);
        }
    }

    /**
     * Propose un nom de sortie seulement si le champ est vide ou contient la proposition précédente.
     */
    private static String suggest(TextField output, String lastSuggestion, String inputText,
                                  String suffix, String extension) {
        if (output == null) {
            return lastSuggestion;
        }
        if (inputText == null || inputText.isBlank()) {
            return lastSuggestion;
        }
        Path in = Path.of(inputText.trim());
        String name = in.getFileName() == null ? "output" : in.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        Path dir = in.getParent();
        String outName = base + suffix + "." + extension;
        String suggestion = (dir == null ? Path.of(outName) : dir.resolve(outName)).toString();
        String current = output.getText();
        if (current == null || current.isBlank() || current.equals(lastSuggestion)) {
            output.setText(suggestion);
        }
        return suggestion;
    }

    private static String extension(String path, String def) {
        if (path == null || path.isBlank()) {
            return def;
        }
        String name = Path.of(path.trim()).getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot > 0 && dot < name.length() - 1 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : def;
    }

    private static String formatDuration(double seconds) {
        long total = Math.max(0, Math.round(seconds));
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long s = total % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%02d:%02d", m, s);
    }

    // ---------- Couleurs ----------

    private static Color mix(Color a, Color b, double amount) {
        return new Color(
                a.getRed() * (1 - amount) + b.getRed() * amount,
                a.getGreen() * (1 - amount) + b.getGreen() * amount,
                a.getBlue() * (1 - amount) + b.getBlue() * amount,
                1);
    }

    private static double luminance(Color c) {
        return 0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue();
    }

    private static String toHex(Color c) {
        return String.format("#%02X%02X%02X",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }
}
