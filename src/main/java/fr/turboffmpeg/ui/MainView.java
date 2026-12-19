package fr.turboffmpeg.ui;

import fr.turboffmpeg.Version;
import fr.turboffmpeg.config.AppConfig;
import fr.turboffmpeg.config.PresetStore;
import fr.turboffmpeg.engine.CommandBuilder;
import fr.turboffmpeg.engine.FfmpegLocator;
import fr.turboffmpeg.engine.FfmpegTask;
import fr.turboffmpeg.engine.HardwareEncoder;
import fr.turboffmpeg.engine.MediaInfo;
import fr.turboffmpeg.engine.OnlineSubtitles;
import fr.turboffmpeg.engine.ProbeService;
import fr.turboffmpeg.engine.SubtitleArchive;
import fr.turboffmpeg.engine.SubtitleText;
import fr.turboffmpeg.engine.SubtitleTiming;
import fr.turboffmpeg.engine.UpdateChecker;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import fr.turboffmpeg.i18n.Flags;
import fr.turboffmpeg.i18n.I18n;
import fr.turboffmpeg.theme.Theme;
import fr.turboffmpeg.theme.ThemeManager;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.TitledPane;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import javafx.scene.paint.Color;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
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

    private enum Page { CONVERT, TRIM, AUDIO, SUBS, BATCH }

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
    private RuneRing runeRing;
    private VBox sidebar;
    private ScrollPane sidebarScroll;

    // Bas de fenêtre
    private final ProgressBar progressBar = new ProgressBar(0);
    private final Label progressPercent = new Label("");
    private final Label progressText = new Label(t("status.ready"));
    private final Label queueLabel = new Label("");
    private final Deque<QueuedJob> pendingJobs = new ArrayDeque<>();
    private boolean sameOutputFolder = true;
    private boolean autoUpdate = true;
    private boolean verboseMode;
    private TitledPane logPane;
    private Path defaultOutputDir;
    private final Label plannedOutput = new Label("");
    private HBox plannedOutputRow;
    private final Button openOutputButton = new Button();
    private final Button runButton = new Button(t("bottom.run"));
    private final Button pauseButton = new Button(t("bottom.pause"));
    private final Button cancelButton = new Button(t("bottom.cancel"));
    private final TextArea logArea = new TextArea();
    private volatile FfmpegTask currentTask;
    private Path lastOutput;
    private TextField activeOutput;
    private Button convBrowseButton;
    private Button trimBrowseButton;
    private Button extractBrowseButton;
    private Button normBrowseButton;
    private Button replaceBrowseButton;
    private Button subBrowseButton;
    private Button lastBrowseButton;
    private volatile boolean running;
    private volatile boolean cancelRequested;
    private volatile boolean paused;

    // Préréglages, matériel, mise à jour
    private final PresetStore presets;
    private HardwareEncoder.Encoder hardware;
    private CheckBox convHardware;
    private CheckBox batchHardware;

    // Convertir : taille cible, filtres, aperçu
    private ComboBox<String> presetBox;
    private CheckBox convTargetSizeEnable;
    private TextField convTargetSize;
    private ComboBox<String> convRotate;
    private TextField convCrop;
    private CheckBox convSharpen;
    private CheckBox convDenoise;
    private CheckBox convStabilize;
    private ImageView convThumb;
    private HBox convMediaRow;
    private PauseTransition convDebounce;
    private String convAnalyzed = "";

    // Traitement par lots
    private final ObservableList<BatchItem> batchItems = FXCollections.observableArrayList();
    private ListView<BatchItem> batchList;
    private Label batchCount;
    private TextField batchFolder;
    private CheckBox batchSameFolder;
    private ComboBox<String> batchContainer;
    private ComboBox<String> batchVideoCodec;
    private ComboBox<String> batchAudioCodec;
    private Slider batchCrf;
    private Label batchCrfLabel;
    private volatile boolean batchRunning;
    private volatile BatchItem activeBatchItem;
    private int batchIndex = -1;
    private int batchSuccess;
    private int batchFailed;
    private String batchRunContainer;
    private String batchRunVideoCodec;
    private String batchRunAudioCodec;
    private int batchRunCrf;
    private String batchRunFolder;
    private boolean batchRunSameFolder;
    private String batchRunHardware;
    private ComboBox<String> batchPresetBox;
    private boolean batchStateLoaded;

    // Convertir
    private TextField convInput;
    private TextField convOutput;
    private ComboBox<String> convContainer;
    private ComboBox<String> convVideoCodec;
    private ComboBox<String> convAudioCodec;
    private Slider convCrf;
    private Label convCrfLabel;
    private ComboBox<String> convDevice;
    private MediaInfo convSourceInfo;
    private FlowPane convSummary;
    private Label convSummarySource;
    private Label convSummaryTarget;
    private VBox convTracksBox;
    private VBox convAudioTracksSection;
    private VBox convSubTracksSection;
    private FlowPane convAudioTrackList;
    private FlowPane convSubTrackList;
    private final List<ToggleButton> convAudioTrackButtons = new ArrayList<>();
    private final List<ToggleButton> convSubTrackButtons = new ArrayList<>();
    private double lastEtaSeconds = -1;
    private ComboBox<String> convResolution;
    private HBox convUpscaleBox;
    private TextField convUpscaleField;
    private HBox convCustomBox;
    private TextField convCustomWidth;
    private TextField convCustomHeight;
    private ComboBox<String> convFps;
    private ComboBox<String> convBitrate;
    private CheckBox convSubs;
    private MessageBar convInfo;
    private String convLastSuggestion = "";

    // Couper
    private TextField trimInput;
    private TextField trimOutput;
    private TextField trimStart;
    private TextField trimDuration;
    private TextField trimEnd;
    private CheckBox trimCopy;
    private MessageBar trimInfo;
    private String trimLastSuggestion = "";
    private ImageView trimThumbStart;
    private ImageView trimThumbEnd;
    private HBox trimPreviewBox;
    private PauseTransition trimPreviewDebounce;
    private String trimPreviewKey = "";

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
    private MessageBar audioInfo;
    private VBox audioConvBox;
    private TextField audioConvInput;
    private TextField audioConvOutput;
    private ComboBox<String> audioConvFormat;
    private Button audioConvBrowseButton;
    private String audioConvLastSuggestion = "";
    private VBox audioAddBox;
    private TextField audioAddVideo;
    private TextField audioAddSource;
    private ComboBox<String> audioAddTrack;
    private TextField audioAddLanguage;
    private TextField audioAddTitle;
    private TextField audioAddOutput;
    private Button audioAddBrowseButton;
    private String audioAddLastSuggestion = "";
    private int audioAddSourceAudioCount;

    // Sous-titres
    private ComboBox<String> subMode;
    private VBox subFileBox;
    private VBox subStreamBox;
    private TextField subVideo;
    private TextField subOutput;
    private ListView<SubtitleEntry> subFilesList;
    private final ObservableList<SubtitleEntry> subEntries = FXCollections.observableArrayList();
    private Button subAddFilesButton;
    private Button subRemoveFilesButton;
    private boolean subEntryUpdating;
    private int subExistingCount;
    private ComboBox<String> subLanguage;
    private TextField subTitle;
    private ComboBox<String> subStream;
    private TextField subOffset;
    private ComboBox<String> subRemoveTrack;
    private CheckBox subExtractAll;
    private Node subStreamRowNode;
    private Node subRemoveRowNode;
    private MessageBar subInfo;
    private String subLastSuggestion = "";
    // Sous-titres en ligne
    private TextField onlineQuery;
    private ComboBox<String> onlineLanguage;
    private ComboBox<OnlineSubtitles.Result> onlineResults;
    private Button onlineSearchButton;
    private Button onlineImportButton;
    private VBox onlineBox;
    private MessageBar onlineInfo;
    private String onlineAutoQuery = "";

    private static final int AUDIO_CONVERT = 0;
    private static final int AUDIO_EXTRACT = 1;
    private static final int AUDIO_NORMALIZE = 2;
    private static final int AUDIO_REPLACE = 3;
    private static final int AUDIO_ADD = 4;
    private static final int SUBS_ADD = 0;
    private static final int SUBS_BURN = 1;
    private static final int SUBS_EXTRACT = 2;
    private static final int SUBS_REMOVE = 3;

    /** Un fichier de sous-titres ajouté manuellement (nombre illimité). */
    private static final class SubtitleEntry {
        final Path file;
        String language;
        String title;

        SubtitleEntry(Path file, String language, String title) {
            this.file = file;
            this.language = language == null ? "" : language;
            this.title = title == null ? "" : title;
        }

        String display() {
            String name = file.getFileName() == null ? file.toString() : file.getFileName().toString();
            StringBuilder sb = new StringBuilder(name);
            if (language != null && !language.isBlank()) {
                sb.append(" [").append(language).append("]");
            }
            if (title != null && !title.isBlank()) {
                sb.append(" · ").append(title);
            }
            return sb.toString();
        }
    }

    public MainView(AppConfig config, ThemeManager themes) {
        this.config = config;
        this.themes = themes;
        this.presets = new PresetStore(config.dir());
        SoundPlayer.setEnabled(!"false".equalsIgnoreCase(config.get("sound.enabled", "true")));
        sameOutputFolder = !"false".equalsIgnoreCase(config.get("output.sameFolder", "true"));
        autoUpdate = !"false".equalsIgnoreCase(config.get("update.auto", "true"));
        verboseMode = "true".equalsIgnoreCase(config.get("log.verbose", "false"));
        String configuredOutDir = config.get("output.dir", "");
        if (configuredOutDir != null && !configuredOutDir.isBlank()) {
            try {
                defaultOutputDir = Path.of(configuredOutDir.trim()).toAbsolutePath().normalize();
            } catch (RuntimeException ignored) {
                defaultOutputDir = null;
            }
        }
        getStyleClass().add("background-root");
        // La taille minimale de la fenetre ne doit pas dependre du contenu : sinon la fenetre
        // depasse de l'ecran sur les petits ecrans et la barre du bas disparait.
        setMinWidth(0);
        setMinHeight(0);
        setNodeOrientation(I18n.isRtl(I18n.current()) ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);

        binaries = FfmpegLocator.locate(config.get("ffmpeg.path", ""));

        addEventFilter(DragEvent.DRAG_OVER, e -> {
            if (e.getDragboard().hasFiles()) {
                e.acceptTransferModes(TransferMode.COPY);
                if (!getStyleClass().contains("drag-over")) {
                    getStyleClass().add("drag-over");
                }
            }
            e.consume();
        });
        addEventFilter(DragEvent.DRAG_EXITED, e -> getStyleClass().remove("drag-over"));
        addEventFilter(DragEvent.DRAG_DROPPED, e -> {
            getStyleClass().remove("drag-over");
            if (e.getDragboard().hasFiles()) {
                handleDroppedFiles(e.getDragboard().getFiles());
                e.setDropCompleted(true);
            }
            e.consume();
        });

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
        startHardwareDetection();
        checkForUpdates(false);
        sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null) {
                scene.widthProperty().addListener((o, a, b) -> updateResponsiveLayout());
                updateResponsiveLayout();
            }
        });
    }

    private void updateResponsiveLayout() {
        if (sidebar == null) {
            return;
        }
        double width = getScene() == null ? 1120 : getScene().getWidth();
        boolean compact = width > 0 && width < 1080;
        double minW = compact ? 206 : 220;
        double prefW = compact ? 216 : 230;
        sidebar.setMinWidth(0);
        sidebar.setPrefWidth(prefW);
        if (sidebarScroll != null) {
            sidebarScroll.setMinWidth(minW);
            sidebarScroll.setPrefWidth(prefW);
            sidebarScroll.setMaxWidth(prefW);
        }
    }

    // ------------------------------------------------------------------
    // Barre latérale
    // ------------------------------------------------------------------

    private Node buildSidebar() {
        Label brand = new Label("TurboFFMPEG");
        brand.getStyleClass().add("brand");
        ImageView logo = new ImageView(AppIcon.image());
        logo.setFitWidth(32);
        logo.setFitHeight(32);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);
        HBox brandRow = new HBox(8, logo, brand);
        brandRow.setAlignment(Pos.CENTER_LEFT);
        Label sub = new Label(t("app.subtitle"));
        sub.getStyleClass().add("brand-sub");

        ToggleGroup group = new ToggleGroup();
        VBox nav = new VBox(6,
                navButton(t("nav.convert"), Icons.CONVERT, Page.CONVERT, group),
                navButton(t("nav.trim"), Icons.TRIM, Page.TRIM, group),
                navButton(t("nav.audio"), Icons.AUDIO, Page.AUDIO, group),
                navButton(t("nav.subs"), Icons.SUBS, Page.SUBS, group),
                navButton(t("nav.batch"), Icons.BATCH, Page.BATCH, group));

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
        settings.setAlignment(Pos.CENTER_LEFT);
        settings.setContentDisplay(ContentDisplay.LEFT);
        settings.setGraphicTextGap(10);
        settings.setGraphic(Icons.icon(Icons.SETTINGS, 16));
        settings.setOnAction(e -> openSettingsDialog());

        Button about = new Button(t("about.title"));
        about.getStyleClass().add("ghost");
        about.setMaxWidth(Double.MAX_VALUE);
        about.setAlignment(Pos.CENTER_LEFT);
        about.setContentDisplay(ContentDisplay.LEFT);
        about.setGraphicTextGap(10);
        about.setGraphic(Icons.icon(Icons.ABOUT, 16));
        about.setOnAction(e -> openAboutDialog());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox box = new VBox(8, brandRow, sub, section, nav, spacer,
                new Label(t("ffmpeg.label")), ffmpegStatus, settingsHint, settings, about);
        box.getStyleClass().add("sidebar");
        // La barre laterale defile si la fenetre est petite : les boutons du bas
        // (Reglages, A propos) restent toujours accessibles et ne sont plus coupes.
        box.setMinHeight(Region.USE_PREF_SIZE);
        sidebar = box;
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("sidebar-scroll");
        scroll.setMinWidth(220);
        scroll.setPrefWidth(230);
        scroll.setMaxWidth(230);
        sidebarScroll = scroll;
        return scroll;
    }

    private ToggleButton navButton(String text, String iconPath, Page page, ToggleGroup group) {
        ToggleButton b = new ToggleButton(text);
        b.getStyleClass().add("nav-button");
        b.setGraphic(Icons.icon(iconPath, 18));
        b.setContentDisplay(ContentDisplay.LEFT);
        b.setAlignment(Pos.CENTER_LEFT);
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
        themeBox.setCellFactory(lv -> themeCell());
        themeBox.setButtonCell(themeCell());
        themeBox.getItems().setAll(themes.all());
        themeBox.setValue(currentTheme == null ? themes.byId(config.get("theme", "principal")) : currentTheme);

        Button newTheme = iconButton(Icons.PLUS, t("top.new"));
        newTheme.setOnAction(e -> openThemeDialog());

        Button deleteTheme = iconButton(Icons.TRASH, t("top.delete"));
        Runnable refreshDelete = () -> {
            Theme th = themeBox.getValue();
            deleteTheme.setDisable(th == null || th.builtin());
        };
        themeBox.valueProperty().addListener((o, a, b) -> refreshDelete.run());
        refreshDelete.run();
        deleteTheme.setOnAction(e -> {
            Theme th = themeBox.getValue();
            if (th == null || th.builtin()) {
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle(t("top.delete"));
            confirm.setHeaderText(null);
            confirm.setContentText(t("theme.delete.confirm"));
            confirm.showAndWait().filter(bt -> bt == ButtonType.OK).ifPresent(bt -> {
                themes.deleteCustom(th.id());
                themeBox.getItems().setAll(themes.all());
                Theme fallback = themes.byId("principal");
                themeBox.setValue(fallback);
                config.set("theme", fallback.id());
                config.save();
                applyTheme(fallback);
            });
        });

        themeBox.setOnAction(e -> {
            Theme th = themeBox.getValue();
            if (th != null) {
                applyTheme(th);
                config.set("theme", th.id());
                config.save();
            }
        });

        HBox bar = new HBox(8, titles, spacer, themeLabel, themeBox, newTheme, deleteTheme);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("topbar");

        Label devNotice = new Label(t("dev.notice"));
        devNotice.setWrapText(true);
        devNotice.setMaxWidth(Double.MAX_VALUE);
        devNotice.getStyleClass().add("dev-banner");

        VBox top = new VBox(bar, devNotice);
        top.getStyleClass().add("top-container");
        return top;
    }

    /** Affiche seulement le nom du theme (pas de pastille de couleur pour eviter la confusion). */
    private ListCell<Theme> themeCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Theme th, boolean empty) {
                super.updateItem(th, empty);
                if (empty || th == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                setText(th.name());
                setGraphic(null);
            }
        };
    }

    private Button iconButton(String iconPath, String tooltip) {
        Button b = new Button();
        b.getStyleClass().addAll("ghost", "icon-button");
        b.setGraphic(Icons.icon(iconPath, 16));
        b.setTooltip(new Tooltip(tooltip));
        return b;
    }

    private Node buildCenter() {
        contentHolder.setMaxWidth(1060);
        contentHolder.setAlignment(Pos.TOP_LEFT);
        StackPane wrapper = new StackPane(contentHolder);
        wrapper.setAlignment(Pos.TOP_CENTER);
        contentHolder.setMinHeight(0);
        contentHolder.setMinWidth(0);
        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setMinWidth(0);
        scroll.setMinHeight(0);
        scroll.setPrefViewportWidth(560);
        scroll.setPrefViewportHeight(280);
        runeRing = new RuneRing();
        return new StackPane(scroll, runeRing);
    }

    private Node buildBottomBar() {
        progressBar.setPrefWidth(190);
        progressBar.setMaxWidth(190);
        progressPercent.getStyleClass().add("progress-percent");
        progressText.getStyleClass().add("field-label");
        progressText.setMaxWidth(260);

        queueLabel.getStyleClass().add("field-label");
        queueLabel.setStyle("-fx-text-fill: -t-accent; -fx-font-weight: bold;");
        show(queueLabel, false);

        plannedOutput.getStyleClass().add("planned-output");
        plannedOutput.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(plannedOutput, Priority.ALWAYS);
        plannedOutputRow = new HBox(6, Icons.icon(Icons.FOLDER, 13), plannedOutput);
        plannedOutputRow.setAlignment(Pos.CENTER_LEFT);
        show(plannedOutputRow, false);

        openOutputButton.setText(t("status.openFolder"));
        openOutputButton.setGraphic(Icons.icon(Icons.FOLDER, 15));
        openOutputButton.getStyleClass().add("ghost");
        openOutputButton.setVisible(false);
        openOutputButton.setManaged(false);
        openOutputButton.setOnAction(e -> openOutputFolder());

        runButton.setGraphic(Icons.icon(Icons.PLAY, 15));
        runButton.getStyleClass().add("primary");
        pauseButton.getStyleClass().add("ghost");
        pauseButton.setDisable(true);
        pauseButton.setOnAction(e -> togglePause());
        cancelButton.setGraphic(Icons.icon(Icons.CANCEL, 15));
        cancelButton.getStyleClass().add("danger");
        cancelButton.setDisable(true);

        Button copyLog = new Button(t("bottom.copyLog"));
        copyLog.getStyleClass().add("ghost");
        copyLog.setOnAction(e -> {
            javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
            content.putString(logArea.getText() == null ? "" : logArea.getText());
            javafx.scene.input.Clipboard.getSystemClipboard().setContent(content);
            setStatus(t("bottom.logCopied"), false, false);
        });

        Button clearLog = new Button(t("bottom.clear"));
        clearLog.getStyleClass().add("ghost");
        clearLog.setOnAction(e -> logArea.clear());

        logArea.setEditable(false);
        logArea.setPrefRowCount(5);
        logArea.getStyleClass().add("log-area");

        logPane = new TitledPane(t("bottom.log"), logArea);
        logPane.setExpanded(false);
        logPane.getStyleClass().add("log-pane");

        runButton.setOnAction(e -> runCurrentPage());
        cancelButton.setOnAction(e -> cancelCurrentTask());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(10, progressBar, progressPercent, progressText, queueLabel, spacer,
                openOutputButton, runButton, pauseButton, cancelButton, copyLog, clearLog);
        row.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(8, logPane, plannedOutputRow, row);
        box.getStyleClass().add("bottom-bar");
        return box;
    }

    public void cancelCurrentTask() {
        if (!pendingJobs.isEmpty()) {
            pendingJobs.clear();
            updateQueueUi();
        }
        if (batchRunning) {
            batchRunning = false;
        }
        if (!running) {
            return;
        }
        cancelRequested = true;
        FfmpegTask task = currentTask;
        if (task != null) {
            task.cancel();
        }
    }

    private void togglePause() {
        if (!running || currentTask == null) {
            return;
        }
        paused = !paused;
        if (paused) {
            currentTask.pause();
            pauseButton.setText(t("bottom.resume"));
            progressText.getStyleClass().removeAll("status-ok", "status-err");
            progressText.setText(t("status.paused"));
            SoundPlayer.play(SoundPlayer.Cue.PAUSE);
        } else {
            currentTask.resume();
            pauseButton.setText(t("bottom.pause"));
            SoundPlayer.play(SoundPlayer.Cue.RESUME);
        }
    }

    private void openOutputFolder() {
        try {
            Path dir = lastOutput == null ? null : lastOutput.getParent();
            if (dir == null) {
                return;
            }
            if (openExternal(dir.toString())) {
                return;
            }
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(t("about.title"));
            alert.setHeaderText(null);
            alert.setContentText(dir.toString());
            alert.showAndWait();
        } catch (Throwable e) {
            // Un clic sur ce bouton ne doit jamais faire planter l'application.
            appendLog("Ouvrir le dossier : " + e);
        }
    }

    /**
     * Ouvre un dossier ou un lien avec l'outil du système (xdg-open, gio, explorer, open).
     * N'utilise pas java.awt.Desktop : sous Linux, le chargement d'AWT peut faire planter la JVM
     * (incompatibilité GTK/X11 entre le JDK et le système).
     */
    private static boolean openExternal(String target) {
        if (target == null || target.isBlank()) {
            return false;
        }
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        List<String[]> commands = new ArrayList<>();
        if (os.contains("win")) {
            commands.add(new String[]{"rundll32", "url.dll,FileProtocolHandler", target});
            commands.add(new String[]{"explorer.exe", target});
        } else if (os.contains("mac")) {
            commands.add(new String[]{"open", target});
        } else {
            commands.add(new String[]{"xdg-open", target});
            commands.add(new String[]{"gio", "open", target});
        }
        for (String[] cmd : commands) {
            try {
                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
                pb.redirectError(ProcessBuilder.Redirect.DISCARD);
                pb.start();
                return true;
            } catch (Exception ignored) {
                // Essayer l'outil suivant.
            }
        }
        return false;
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
            case BATCH -> {
                pageTitle.setText(t("page.batch.title"));
                pageSubtitle.setText(t("page.batch.subtitle"));
                contentHolder.getChildren().setAll(buildBatchPage());
            }
        }
        refreshPlannedOutput();
        updateQueueUi();
    }

    public void openFileForCurrentPage() {
        Button target = null;
        switch (currentPage) {
            case CONVERT -> target = convBrowseButton;
            case TRIM -> target = trimBrowseButton;
            case AUDIO -> {
                int mode = audioMode == null ? AUDIO_CONVERT : audioMode.getSelectionModel().getSelectedIndex();
                target = mode == AUDIO_CONVERT ? audioConvBrowseButton
                        : mode == AUDIO_EXTRACT ? extractBrowseButton
                        : mode == AUDIO_NORMALIZE ? normBrowseButton
                        : mode == AUDIO_ADD ? audioAddBrowseButton : replaceBrowseButton;
            }
            case SUBS -> target = subBrowseButton;
            case BATCH -> target = lastBrowseButton;
        }
        if (target != null) {
            target.fire();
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
        convDebounce = new PauseTransition(Duration.millis(450));
        convDebounce.setOnFinished(e -> {
            if (convInput == null) {
                return;
            }
            String text = convInput.getText() == null ? "" : convInput.getText().trim();
            if (text.isEmpty()) {
                return;
            }
            try {
                Path p = Path.of(text);
                if (Files.isRegularFile(p)) {
                    analyzeConvertInput(p);
                }
            } catch (RuntimeException ignored) {
                // Chemin en cours de saisie.
            }
        });
        convInput.textProperty().addListener((o, a, b) -> {
            convDebounce.playFromStart();
            String current = b == null ? "" : b.trim();
            if (!current.equals(convAnalyzed)) {
                convSourceInfo = null;
            }
            updateConvSuggestion();
        });
        convOutput = new TextField();
        convOutput.setPromptText(t("convert.prompt.output"));
        convContainer = new ComboBox<>();
        convContainer.getItems().setAll(CommandBuilder.CONTAINERS);
        convContainer.setValue("mp4");

        convVideoCodec = new ComboBox<>();
        convVideoCodec.getItems().setAll(CommandBuilder.videoCodecsFor("mp4"));
        convVideoCodec.setValue("libx264");
        convAudioCodec = new ComboBox<>();
        convAudioCodec.getItems().setAll(CommandBuilder.audioCodecsFor("mp4"));
        convAudioCodec.setValue("aac");

        convCrf = new Slider(0, 51, 23);
        convCrf.setShowTickLabels(false);
        convCrf.setBlockIncrement(1);
        convCrf.setPrefWidth(220);
        convCrfLabel = new Label(crfText(23));
        convCrfLabel.getStyleClass().add("value-badge");
        convCrf.valueProperty().addListener((o, a, b) -> {
            convCrfLabel.setText(crfText((int) Math.round(b.doubleValue())));
            updateConvSummary();
        });

        convResolution = new ComboBox<>();
        convResolution.getItems().setAll(CommandBuilder.RESOLUTIONS);
        convResolution.setConverter(new StringConverter<>() {
            @Override
            public String toString(String value) {
                if ("upscale".equals(value)) {
                    return t("convert.resolution.upscale");
                }
                if ("custom".equals(value)) {
                    return t("convert.resolution.custom");
                }
                return CommandBuilder.resolutionLabel(value, t("convert.resolution.original"));
            }

            @Override
            public String fromString(String text) {
                return text;
            }
        });
        convResolution.setValue("auto");
        convUpscaleField = new TextField("2");
        convUpscaleField.setPrefWidth(64);
        convUpscaleField.setMaxWidth(64);
        convUpscaleField.setPromptText("2");
        Label upscaleTimes = new Label("×");
        convUpscaleBox = new HBox(6, upscaleTimes, convUpscaleField);
        convUpscaleBox.setAlignment(Pos.CENTER_LEFT);
        convCustomWidth = new TextField();
        convCustomWidth.setPrefWidth(68);
        convCustomWidth.setMaxWidth(68);
        convCustomWidth.setPromptText("1280");
        convCustomHeight = new TextField();
        convCustomHeight.setPrefWidth(68);
        convCustomHeight.setMaxWidth(68);
        convCustomHeight.setPromptText("720");
        convCustomBox = new HBox(6, convCustomWidth, new Label("×"), convCustomHeight);
        convCustomBox.setAlignment(Pos.CENTER_LEFT);
        HBox resolutionRow = new HBox(8, convResolution, convUpscaleBox, convCustomBox);
        resolutionRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(convResolution, Priority.ALWAYS);
        convResolution.setMaxWidth(Double.MAX_VALUE);
        convResolution.valueProperty().addListener((o, a, b) -> {
            syncUpscaleBox();
            updateConvSummary();
        });
        syncUpscaleBox();
        convFps = new ComboBox<>();
        convFps.getItems().setAll("auto", "24", "25", "30", "50", "60");
        convFps.setValue("auto");
        convBitrate = new ComboBox<>();
        convBitrate.getItems().setAll("128k", "192k", "256k", "320k");
        convBitrate.setValue("192k");
        convSubs = new CheckBox(t("convert.subs.copy"));
        convFps.setOnAction(e -> updateConvSummary());
        convBitrate.setOnAction(e -> updateConvSummary());
        convAudioCodec.setOnAction(e -> updateConvSummary());
        convVideoCodec.setOnAction(e -> updateConvSummary());
        convInfo = new MessageBar();
        convInfo.setMessage(t("common.info.chooseFile"), "info");

        HBox inputRow = fileRow(convInput, t("common.browse"), false, file -> setConvertInput(file.toPath()));
        convBrowseButton = lastBrowseButton;
        HBox outputRow = fileRow(convOutput, t("common.saveAs"), true, file -> convOutput.setText(file.getAbsolutePath()));
        trackOutput(convOutput);
        convThumb = new ImageView();
        convThumb.setFitWidth(160);
        convThumb.setPreserveRatio(true);
        convThumb.setSmooth(true);
        show(convThumb, false);
        convMediaRow = new HBox(12, convThumb, convInfo);
        convMediaRow.setAlignment(Pos.TOP_LEFT);
        convSummarySource = new Label();
        convSummarySource.getStyleClass().addAll("info-chip", "msg-info");
        convSummaryTarget = new Label();
        convSummaryTarget.getStyleClass().addAll("info-chip", "msg-ok");
        convSummary = new FlowPane(8, 8, convSummarySource, convSummaryTarget);
        convSummary.setAlignment(Pos.CENTER_LEFT);
        convSummary.setMaxWidth(Double.MAX_VALUE);
        show(convSummary, false);
        convUpscaleField.textProperty().addListener((o, a, b) -> updateConvSummary());
        convCustomWidth.textProperty().addListener((o, a, b) -> updateConvSummary());
        convCustomHeight.textProperty().addListener((o, a, b) -> updateConvSummary());
        convContainer.setOnAction(e -> {
            onContainerChanged();
            updateConvSuggestion();
        });

        // Appareil cible : remplit les reglages avec un profil pret a l'emploi.
        convDevice = new ComboBox<>();
        convDevice.getItems().setAll("none", "android", "androidAudio", "iphone", "windows", "mac", "tv",
                "youtube", "mp3", "flac");
        convDevice.setConverter(new StringConverter<>() {
            @Override
            public String toString(String value) {
                return value == null ? "" : t("device." + value);
            }

            @Override
            public String fromString(String text) {
                return text;
            }
        });
        convDevice.setValue("none");
        convDevice.setMaxWidth(Double.MAX_VALUE);
        convDevice.setOnAction(e -> applyDeviceProfile());

        convTargetSizeEnable = new CheckBox(t("convert.targetSize.enable"));
        convTargetSize = new TextField();
        convTargetSize.setPromptText(t("convert.targetSize.prompt"));
        convTargetSize.setPrefWidth(120);
        convTargetSize.setMaxWidth(120);
        convTargetSize.setDisable(true);
        convTargetSizeEnable.selectedProperty().addListener((o, a, b) -> {
            convTargetSize.setDisable(!b);
            updateConvSummary();
        });
        convTargetSize.textProperty().addListener((o, a, b) -> updateConvSummary());
        Label targetHint = new Label(t("convert.targetSize.hint"));
        targetHint.getStyleClass().add("hint");
        targetHint.setWrapText(true);
        VBox targetBox = new VBox(6, new HBox(10, convTargetSizeEnable, convTargetSize), targetHint);

        GridPane grid = formGrid();
        int r = 0;
        addRow(grid, r++, t("convert.device"), convDevice);
        addRow(grid, r++, t("convert.format"), convContainer);
        addRow(grid, r++, t("convert.vcodec"), convVideoCodec);
        Region crfSpacer = new Region();
        HBox.setHgrow(crfSpacer, Priority.ALWAYS);
        Label crfBest = new Label(t("crf.best"));
        Label crfSmaller = new Label(t("crf.smaller"));
        crfBest.getStyleClass().add("slider-scale");
        crfSmaller.getStyleClass().add("slider-scale");
        HBox crfScale = new HBox(crfBest, crfSpacer, crfSmaller);
        crfScale.setPrefWidth(220);
        crfScale.setMaxWidth(220);
        VBox crfBlock = new VBox(4, new HBox(10, convCrf, convCrfLabel), crfScale);
        String crfTip = t("convert.quality.tip");
        addRow(grid, r++, t("convert.quality"), crfBlock, crfTip);
        convCrf.setTooltip(new Tooltip(crfTip));
        convCrfLabel.setTooltip(new Tooltip(crfTip));
        addRow(grid, r++, t("convert.targetSize"), targetBox);
        addRow(grid, r++, t("convert.resolution"), resolutionRow);
        addRow(grid, r++, t("convert.fps"), convFps);
        addRow(grid, r++, t("convert.acodec"), convAudioCodec);
        addRow(grid, r++, t("convert.bitrate"), convBitrate);
        addRow(grid, r++, t("convert.subs"), convSubs);

        convHardware = new CheckBox();
        convHardware.setDisable(true);
        convHardware.setTooltip(new Tooltip(t("convert.hardware.none")));
        grid.add(convHardware, 0, r++, 2, 1);

        // Préréglages
        Label presetLabel = new Label(t("preset.label"));
        presetLabel.getStyleClass().add("field-label");
        presetBox = new ComboBox<>();
        presetBox.setPrefWidth(220);
        Button savePreset = new Button(t("preset.save"));
        savePreset.getStyleClass().add("ghost");
        Button deletePreset = new Button(t("preset.delete"));
        deletePreset.getStyleClass().add("ghost");
        presetBox.setOnAction(e -> applySelectedPreset());
        savePreset.setOnAction(e -> savePresetDialog());
        deletePreset.setOnAction(e -> deleteSelectedPreset());
        HBox presetRow = new HBox(8, presetLabel, presetBox, savePreset, deletePreset);
        presetRow.setAlignment(Pos.CENTER_LEFT);
        refreshPresetBox();

        Label hint = new Label(t("convert.hint"));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        // Filtres d'amélioration
        convRotate = new ComboBox<>();
        convRotate.getItems().setAll(t("filters.rotate.auto"), "90", "180", "270");
        convRotate.setValue(t("filters.rotate.auto"));
        convCrop = new TextField();
        convCrop.setPromptText(t("filters.crop.prompt"));
        convSharpen = new CheckBox(t("filters.sharpen"));
        convDenoise = new CheckBox(t("filters.denoise"));
        convStabilize = new CheckBox(t("filters.stabilize"));
        GridPane filterGrid = formGrid();
        addRow(filterGrid, 0, t("filters.rotate"), convRotate);
        addRow(filterGrid, 1, t("filters.crop"), convCrop);
        HBox filterChecks = new HBox(18, convSharpen, convDenoise, convStabilize);
        filterChecks.setAlignment(Pos.CENTER_LEFT);
        VBox filterCard = card(t("convert.filters"), filterGrid, filterChecks);

        convAudioTrackList = new FlowPane(8, 8);
        convSubTrackList = new FlowPane(8, 8);
        Label tracksHint = new Label(t("convert.tracks.hint"));
        tracksHint.getStyleClass().add("hint");
        tracksHint.setWrapText(true);
        Label audioTracksTitle = label(t("convert.tracks.audio"));
        Label subTracksTitle = label(t("convert.tracks.subs"));
        convAudioTracksSection = new VBox(6, audioTracksTitle, convAudioTrackList);
        convSubTracksSection = new VBox(6, subTracksTitle, convSubTrackList);
        convTracksBox = new VBox(10, convAudioTracksSection, convSubTracksSection, tracksHint);
        show(convAudioTracksSection, false);
        show(convSubTracksSection, false);
        show(convTracksBox, false);

        VBox fileCard = card(t("convert.card.file"), inputRow, outputRow, convMediaRow, convTracksBox, convSummary);
        VBox settingsCard = card(t("settings.title"), presetRow, new Separator(), grid, hint);
        return new VBox(16, fileCard, settingsCard, filterCard);
    }

    private void setConvertInput(Path file) {
        if (convInput == null) {
            return;
        }
        convInput.setText(file.toString());
        analyzeConvertInput(file);
    }

    private void analyzeConvertInput(Path file) {
        String key = file.toString();
        if (convInfo == null || key.equals(convAnalyzed)) {
            return;
        }
        convAnalyzed = key;
        convSourceInfo = null;
        updateConvTrackPickers(null);
        convInfo.setMessage(t("common.info.chooseFile"), "info");
        show(convThumb, false);
        updateConvSuggestion();
        probeAsync(file, info -> Platform.runLater(() -> {
            if (convInfo != null) {
                convInfo.setMediaInfo(info, null);
            }
            if (key.equals(convAnalyzed)) {
                convSourceInfo = info;
                updateConvTrackPickers(info);
            }
            updateConvSuggestion();
        }), err -> Platform.runLater(() -> {
            if (convInfo != null) {
                convInfo.setError(f("common.analysisError", err));
            }
        }));
        generateThumbnail(file);
    }

    private void generateThumbnail(Path file) {
        if (binaries == null || binaries.ffmpeg() == null) {
            return;
        }
        FfmpegLocator.Binaries bin = binaries;
        probePool.submit(() -> {
            try {
                Path out = Files.createTempFile("turboffmpeg-thumb", ".png");
                out.toFile().deleteOnExit();
                Path thumb = ProbeService.thumbnail(bin.ffmpeg(), file, out, 320);
                if (thumb != null) {
                    Image img = new Image(thumb.toUri().toString(), 320, 0, true, true);
                    Platform.runLater(() -> {
                        if (convThumb != null && convInput != null && file.toString().equals(convInput.getText().trim())) {
                            convThumb.setImage(img);
                            show(convThumb, true);
                        }
                    });
                }
            } catch (Exception ignored) {
                // Pas de miniature : la fiche texte reste affichée.
            }
        });
    }

    private void refreshPresetBox() {
        if (presetBox == null) {
            return;
        }
        List<String> names = new ArrayList<>();
        names.add(t("preset.none"));
        for (PresetStore.Preset p : presets.list()) {
            names.add(p.name());
        }
        presetBox.getItems().setAll(names);
        presetBox.setValue(names.get(0));
    }

    private void applySelectedPreset() {
        String name = presetBox == null ? null : presetBox.getValue();
        if (name == null || name.equals(t("preset.none"))) {
            return;
        }
        PresetStore.Preset p = presets.find(name);
        if (p == null || convContainer == null) {
            return;
        }
        if (convDevice != null) {
            convDevice.setValue("none");
        }
        convContainer.setValue(p.container());
        convVideoCodec.setValue(p.videoCodec());
        convAudioCodec.setValue(p.audioCodec());
        convCrf.setValue(p.crf());
        String presetRes = p.resolution();
        if (presetRes != null && presetRes.startsWith("upscale:")) {
            convResolution.setValue("upscale");
            if (convUpscaleField != null) {
                convUpscaleField.setText(presetRes.substring("upscale:".length()));
            }
        } else if (presetRes != null && presetRes.startsWith("custom:")) {
            convResolution.setValue("custom");
            String[] wh = presetRes.substring("custom:".length()).split("x");
            if (convCustomWidth != null && wh.length == 2) {
                convCustomWidth.setText(wh[0]);
                convCustomHeight.setText(wh[1]);
            }
        } else {
            convResolution.setValue(presetRes);
        }
        syncUpscaleBox();
        convFps.setValue(p.fps());
        convBitrate.setValue(p.audioBitrate());
        convSubs.setSelected(p.copySubs());
        onContainerChanged();
        updateConvSuggestion();
    }

    private void savePresetDialog() {
        TextInputDialog dialog = new TextInputDialog(t("preset.dialog.default"));
        dialog.setTitle(t("preset.dialog.title"));
        dialog.setHeaderText(null);
        dialog.setContentText(t("preset.dialog.name"));
        dialog.showAndWait().ifPresent(name -> {
            String n = name.trim();
            if (n.isEmpty()) {
                return;
            }
            try {
                presets.save(new PresetStore.Preset(n, convContainer.getValue(), convVideoCodec.getValue(),
                        convAudioCodec.getValue(), (int) Math.round(convCrf.getValue()), presetResolution(),
                        convFps.getValue(), convBitrate.getValue(), convSubs.isSelected()));
                refreshPresetBox();
                presetBox.setValue(n);
                setStatus(f("preset.saved", n), false);
            } catch (IOException e) {
                setStatus(f("status.error", e.getMessage()), true);
            }
        });
    }

    private void deleteSelectedPreset() {
        String name = presetBox == null ? null : presetBox.getValue();
        if (name == null || name.equals(t("preset.none"))) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(t("preset.delete"));
        confirm.setHeaderText(null);
        confirm.setContentText(t("preset.delete.confirm"));
        confirm.showAndWait().filter(bt -> bt == ButtonType.OK).ifPresent(bt -> {
            presets.delete(name);
            refreshPresetBox();
        });
    }

    /** Affiche le champ du facteur seulement quand « Agrandir » est choisi. */
    private void syncUpscaleBox() {
        if (convUpscaleBox == null || convResolution == null) {
            return;
        }
        String value = convResolution.getValue();
        show(convUpscaleBox, "upscale".equals(value));
        show(convCustomBox, "custom".equals(value));
    }

    /** Remplit les reglages de conversion selon l'appareil choisi. */
    private void applyDeviceProfile() {
        if (convDevice == null || convContainer == null || convResolution == null) {
            return;
        }
        String device = convDevice.getValue();
        if (device == null || "none".equals(device)) {
            return;
        }
        String container = switch (device) {
            case "android", "iphone", "windows", "tv", "youtube" -> "mp4";
            case "mac" -> "mov";
            case "androidAudio" -> "m4a";
            case "mp3" -> "mp3";
            case "flac" -> "flac";
            default -> null;
        };
        if (container == null) {
            return;
        }
        convContainer.setValue(container);
        onContainerChanged();
        boolean video = !CommandBuilder.isAudioContainer(container);
        if (video) {
            convCrf.setValue(23);
            convFps.setValue("auto");
            convResolution.setValue("1920x1080");
            convBitrate.setValue("192k");
        } else if (!"flac".equals(container)) {
            convBitrate.setValue("192k");
        }
        syncUpscaleBox();
        updateConvSuggestion();
    }

    /** Resolution a passer a ffmpeg, ou null si le facteur d'agrandissement est invalide. */
    private String requestedResolution() {
        String value = convResolution.getValue();
        if ("custom".equals(value)) {
            String w = convCustomWidth == null || convCustomWidth.getText() == null
                    ? "" : convCustomWidth.getText().trim();
            String h = convCustomHeight == null || convCustomHeight.getText() == null
                    ? "" : convCustomHeight.getText().trim();
            Integer wi = parseCustomDimension(w);
            Integer hi = parseCustomDimension(h);
            if (wi == null || hi == null || wi % 2 != 0 || hi % 2 != 0) {
                setStatus(t("error.customResolution"), true);
                return null;
            }
            return "custom:" + wi + "x" + hi;
        }
        if (!"upscale".equals(value)) {
            return value;
        }
        String text = convUpscaleField == null || convUpscaleField.getText() == null
                ? "" : convUpscaleField.getText().trim().replace(',', '.');
        try {
            double factor = Double.parseDouble(text);
            if (!(factor > 0) || Double.isNaN(factor) || Double.isInfinite(factor)) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            setStatus(t("error.upscaleFactor"), true);
            return null;
        }
        return "upscale:" + text;
    }

    /** Largeur ou hauteur saisie : nombre entier entre 2 et 16384, sinon null. */
    private static Integer parseCustomDimension(String text) {
        if (text == null || !text.matches("\\d{1,5}")) {
            return null;
        }
        try {
            int v = Integer.parseInt(text);
            return v >= 2 && v <= 16384 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Valeur enregistree dans le prereglage (le facteur d'agrandissement fait partie de la resolution). */
    private String presetResolution() {
        if ("upscale".equals(convResolution.getValue())) {
            String text = convUpscaleField == null || convUpscaleField.getText() == null
                    ? "" : convUpscaleField.getText().trim().replace(',', '.');
            return "upscale:" + (text.isEmpty() ? "2" : text);
        }
        if ("custom".equals(convResolution.getValue())) {
            String w = convCustomWidth == null || convCustomWidth.getText() == null
                    ? "" : convCustomWidth.getText().trim();
            String h = convCustomHeight == null || convCustomHeight.getText() == null
                    ? "" : convCustomHeight.getText().trim();
            return "custom:" + (w.isEmpty() ? "1280" : w) + "x" + (h.isEmpty() ? "720" : h);
        }
        return convResolution.getValue();
    }

    private void onContainerChanged() {
        String c = convContainer.getValue();
        boolean audioOnly = CommandBuilder.isAudioContainer(c);
        boolean gif = "gif".equals(c);
        convVideoCodec.setDisable(audioOnly || gif);
        convResolution.setDisable(audioOnly || gif);
        if (convUpscaleBox != null) {
            convUpscaleBox.setDisable(audioOnly || gif);
        }
        if (convCustomBox != null) {
            convCustomBox.setDisable(audioOnly || gif);
        }
        syncUpscaleBox();
        convFps.setDisable(audioOnly || gif);
        convCrf.setDisable(audioOnly || gif);
        convSubs.setDisable(audioOnly || gif);
        convAudioCodec.setDisable(gif);
        applyContainerCodecs(c, convVideoCodec, convAudioCodec, audioOnly);
    }

    /** Limite les listes de codecs au conteneur choisi et choisit un codec valide par défaut. */
    private void applyContainerCodecs(String container, ComboBox<String> vcodec, ComboBox<String> acodec,
                                      boolean audioOnly) {
        List<String> vs = CommandBuilder.videoCodecsFor(container);
        List<String> as = CommandBuilder.audioCodecsFor(container);
        vcodec.getItems().setAll(vs);
        if (vs.isEmpty()) {
            vcodec.setValue("copy");
        } else if (!vs.contains(vcodec.getValue())) {
            vcodec.setValue(CommandBuilder.defaultVideoCodecFor(container));
        }
        acodec.getItems().setAll(as);
        if (as.isEmpty()) {
            acodec.setValue("copy");
        } else if (!as.contains(acodec.getValue()) || (audioOnly && "copy".equals(acodec.getValue()))) {
            acodec.setValue(CommandBuilder.defaultAudioCodecFor(container));
        }
    }

    /** Affiche les pistes audio et sous-titres de la source ; un clic sur une piste la retire. */
    private void updateConvTrackPickers(MediaInfo info) {
        if (convTracksBox == null || convAudioTrackList == null || convSubTrackList == null) {
            return;
        }
        convAudioTrackList.getChildren().clear();
        convSubTrackList.getChildren().clear();
        convAudioTrackButtons.clear();
        convSubTrackButtons.clear();
        if (info != null) {
            int n = 0;
            for (MediaInfo.Stream s : info.audios()) {
                n++;
                convAudioTrackButtons.add(trackToggle(trackLabel(n, s)));
                convAudioTrackList.getChildren().add(convAudioTrackButtons.get(convAudioTrackButtons.size() - 1));
            }
            n = 0;
            for (MediaInfo.Stream s : info.subtitles()) {
                n++;
                convSubTrackButtons.add(trackToggle(trackLabel(n, s)));
                convSubTrackList.getChildren().add(convSubTrackButtons.get(convSubTrackButtons.size() - 1));
            }
        }
        show(convAudioTracksSection, !convAudioTrackButtons.isEmpty());
        show(convSubTracksSection, !convSubTrackButtons.isEmpty());
        show(convTracksBox, !convAudioTrackButtons.isEmpty() || !convSubTrackButtons.isEmpty());
    }

    private String trackLabel(int number, MediaInfo.Stream s) {
        return f("subs.trackLabel", number, s.codec())
                + (s.language().isBlank() ? "" : " [" + s.language() + "]")
                + (s.title().isBlank() ? "" : " " + s.title());
    }

    private ToggleButton trackToggle(String baseText) {
        ToggleButton b = new ToggleButton(baseText);
        b.setSelected(true);
        b.getStyleClass().add("track-chip");
        b.setTooltip(new Tooltip(t("convert.tracks.tip")));
        b.selectedProperty().addListener((o, old, selected) -> {
            b.setText(selected ? baseText : "✕ " + baseText);
            b.getStyleClass().remove("track-removed");
            if (!selected) {
                b.getStyleClass().add("track-removed");
            }
        });
        return b;
    }

    private List<Integer> removedTrackIndexes(List<ToggleButton> buttons) {
        List<Integer> removed = new ArrayList<>();
        for (int i = 0; i < buttons.size(); i++) {
            if (!buttons.get(i).isSelected()) {
                removed.add(i);
            }
        }
        return removed;
    }

    private void updateConvSuggestion() {
        String container = convContainer.getValue() == null ? "mp4" : convContainer.getValue();
        convLastSuggestion = suggest(convOutput, convLastSuggestion, convInput.getText(),
                t("suffix.convert"), container);
        updateConvSummary();
    }

    /** Resume affiche pendant la conversion : resolution et taille de la source et de la cible. */
    private void updateConvSummary() {
        if (convSummary == null || convSummarySource == null || convSummaryTarget == null) {
            return;
        }
        MediaInfo info = convSourceInfo;
        if (info == null || convInput == null || convInput.getText() == null
                || convInput.getText().trim().isEmpty()) {
            show(convSummary, false);
            return;
        }
        show(convSummary, true);
        MediaInfo.Stream v = info.firstVideo().orElse(null);
        long sourceSize = info.sizeBytes();
        if (sourceSize <= 0) {
            try {
                Path p = Path.of(convInput.getText().trim());
                if (Files.isRegularFile(p)) {
                    sourceSize = Files.size(p);
                }
            } catch (IOException | RuntimeException ignored) {
                sourceSize = 0;
            }
        }
        String sizeText = sourceSize > 0 ? formatBytes(sourceSize) : null;
        String sourceText;
        if (v != null) {
            sourceText = v.width() + "×" + v.height();
            if (sizeText != null) {
                sourceText += " · " + sizeText;
            }
        } else {
            sourceText = sizeText != null ? sizeText : t("info.noStreams");
        }
        convSummarySource.setText(f("conv.summary.source", sourceText));

        String container = convContainer == null || convContainer.getValue() == null
                ? "mp4" : convContainer.getValue();
        boolean audioOnly = CommandBuilder.isAudioContainer(container);
        boolean gif = "gif".equals(container);
        int[] target = targetDimensions(v, container);
        String targetRes = audioOnly ? t("info.noStreams") : target == null ? "" : target[0] + "×" + target[1];
        String targetSize = targetSizeEstimate(info, v, container, audioOnly, gif, target, sourceSize);
        String targetText;
        if (audioOnly) {
            targetText = targetSize != null ? targetSize : sizeText != null ? sizeText : "";
        } else if (targetRes.isEmpty()) {
            targetText = targetSize != null ? targetSize : "—";
        } else {
            targetText = targetSize != null ? targetRes + " · " + targetSize : targetRes;
        }
        convSummaryTarget.setText(f("conv.summary.target", targetText));
    }

    /** Dimensions de sortie prevues (meme calcul que le filtre ffmpeg), ou null. */
    private int[] targetDimensions(MediaInfo.Stream v, String container) {
        if (v == null || v.width() <= 0 || v.height() <= 0 || CommandBuilder.isAudioContainer(container)
                || "gif".equals(container) || convResolution == null) {
            return null;
        }
        int sw = v.width();
        int sh = v.height();
        String value = convResolution.getValue() == null ? "auto" : convResolution.getValue();
        if ("auto".equals(value)) {
            return new int[]{sw, sh};
        }
        if ("upscale".equals(value)) {
            String text = convUpscaleField == null || convUpscaleField.getText() == null
                    ? "" : convUpscaleField.getText().trim().replace(',', '.');
            try {
                double factor = Double.parseDouble(text);
                if (factor > 0 && !Double.isNaN(factor) && !Double.isInfinite(factor)) {
                    return new int[]{evenRound(sw * factor), evenRound(sh * factor)};
                }
            } catch (NumberFormatException ignored) {
                // Facteur en cours de saisie.
            }
            return null;
        }
        if ("custom".equals(value)) {
            Integer w = parseCustomDimension(convCustomWidth == null ? "" : convCustomWidth.getText());
            Integer h = parseCustomDimension(convCustomHeight == null ? "" : convCustomHeight.getText());
            return w == null || h == null ? null : new int[]{w, h};
        }
        String[] wh = value.split("x");
        if (wh.length != 2 || !wh[0].matches("\\d+") || !wh[1].matches("\\d+")) {
            return null;
        }
        int tw = Integer.parseInt(wh[0]);
        int th = Integer.parseInt(wh[1]);
        double srcRatio = (double) sw / sh;
        double dstRatio = (double) tw / th;
        if (srcRatio > dstRatio) {
            return new int[]{tw, evenRound(tw / srcRatio)};
        }
        return new int[]{evenRound(th * srcRatio), th};
    }

    private static int evenRound(double v) {
        return (int) Math.max(2, Math.round(v / 2.0) * 2L);
    }

    /** Estimation de la taille de sortie, ou null si elle n'est pas calculable. */
    private String targetSizeEstimate(MediaInfo info, MediaInfo.Stream v, String container, boolean audioOnly,
                                      boolean gif, int[] target, long sourceSize) {
        if (convTargetSizeEnable != null && convTargetSizeEnable.isSelected()) {
            Double mb = parseTargetSizeMb();
            if (mb != null) {
                return "≤ " + formatBytes((long) (mb * 1048576.0));
            }
        }
        if (gif) {
            return null;
        }
        if (audioOnly) {
            String acodec = convAudioCodec == null ? "" : String.valueOf(convAudioCodec.getValue());
            if ("flac".equals(acodec) || acodec.startsWith("pcm")) {
                return null;
            }
            int kbps = parseKbps(convBitrate == null ? null : convBitrate.getValue());
            if (kbps <= 0 || info.durationSeconds() <= 0) {
                return null;
            }
            return "≈ " + formatBytes((long) (info.durationSeconds() * kbps * 1000.0 / 8.0));
        }
        if (v == null || sourceSize <= 0) {
            return null;
        }
        String vcodec = convVideoCodec == null ? "" : String.valueOf(convVideoCodec.getValue());
        if ("copy".equals(vcodec)) {
            return "≈ " + formatBytes(sourceSize);
        }
        double pixelRatio = 1.0;
        if (target != null && target[0] > 0 && target[1] > 0) {
            pixelRatio = (double) target[0] * target[1] / ((double) v.width() * v.height());
        }
        double crfFactor = 1.0;
        int crf = convCrf == null ? 23 : (int) Math.round(convCrf.getValue());
        if ("libx264".equals(vcodec) || "libx265".equals(vcodec)) {
            // Regle x264 : 6 points de CRF divisent ou multiplient le debit par 2.
            crfFactor = Math.pow(2.0, (23 - crf) / 6.0);
            if ("libx265".equals(vcodec)) {
                crfFactor *= 0.75;
            }
        }
        return "≈ " + formatBytes((long) (sourceSize * pixelRatio * crfFactor));
    }

    private Double parseTargetSizeMb() {
        if (convTargetSize == null || convTargetSize.getText() == null) {
            return null;
        }
        try {
            double v = Double.parseDouble(convTargetSize.getText().trim().replace(',', '.'));
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parseKbps(String value) {
        if (value == null) {
            return 0;
        }
        String b = value.trim().toLowerCase(Locale.ROOT);
        if (b.endsWith("k")) {
            b = b.substring(0, b.length() - 1);
        }
        try {
            return Math.max(0, Integer.parseInt(b.trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String formatBytes(long bytes) {
        if (bytes >= 1073741824L) {
            double gb = bytes / 1073741824.0;
            return String.format(Locale.ROOT, gb >= 10 ? "%.1f GB" : "%.2f GB", gb);
        }
        double mb = bytes / 1048576.0;
        if (mb >= 100) {
            return String.format(Locale.ROOT, "%.0f MB", mb);
        }
        return String.format(Locale.ROOT, "%.1f MB", mb);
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
        trimEnd = new TextField();
        trimEnd.setPromptText(t("trim.prompt.end"));
        trimCopy = new CheckBox(t("trim.copy"));
        trimCopy.setSelected(true);
        trimInfo = new MessageBar();
        trimInfo.setMessage(t("common.info.chooseFile"), "info");
        trimThumbStart = new ImageView();
        trimThumbEnd = new ImageView();
        for (ImageView iv : new ImageView[]{trimThumbStart, trimThumbEnd}) {
            iv.setFitWidth(190);
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
        }
        trimPreviewBox = new HBox(10, trimThumbStart, trimThumbEnd);
        trimPreviewBox.setAlignment(Pos.CENTER_LEFT);
        show(trimPreviewBox, false);
        trimPreviewDebounce = new PauseTransition(Duration.millis(500));
        trimPreviewDebounce.setOnFinished(e -> generateTrimPreviews());
        trimStart.textProperty().addListener((o, a, b) -> trimPreviewDebounce.playFromStart());
        trimEnd.textProperty().addListener((o, a, b) -> trimPreviewDebounce.playFromStart());
        trimDuration.textProperty().addListener((o, a, b) -> trimPreviewDebounce.playFromStart());

        HBox inputRow = fileRow(trimInput, t("common.browse"), false, file -> setTrimInput(file.toPath()));
        trimBrowseButton = lastBrowseButton;
        HBox outputRow = fileRow(trimOutput, t("common.saveAs"), true, file -> trimOutput.setText(file.getAbsolutePath()));
        trackOutput(trimOutput);

        GridPane grid = formGrid();
        int r = 0;
        addRow(grid, r++, t("common.source"), inputRow);
        addRow(grid, r++, t("common.output"), outputRow);
        addRow(grid, r++, t("trim.start"), trimStart);
        addRow(grid, r++, t("trim.duration"), trimDuration);
        addRow(grid, r++, t("trim.end"), trimEnd);
        addRow(grid, r++, t("trim.preview"), trimPreviewBox);
        addRow(grid, r++, t("trim.mode"), trimCopy);

        Label hint = new Label(t("trim.hint"));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        return new VBox(14, card(t("trim.title"), grid, trimInfo, hint));
    }

    private void setTrimInput(Path file) {
        if (trimInput == null) {
            return;
        }
        trimInput.setText(file.toString());
        updateTrimSuggestion();
        probeAsync(file, info -> Platform.runLater(() -> {
            if (trimInfo != null) {
                trimInfo.setMediaInfo(info, null);
            }
            if (trimDuration != null && trimDuration.getText().isBlank() && info.durationSeconds() > 0) {
                trimDuration.setPromptText(f("trim.prompt.total", info.durationText()));
            }
            updateTrimSuggestion();
            trimPreviewKey = "";
            generateTrimPreviews();
        }), err -> Platform.runLater(() -> {
            if (trimInfo != null) {
                trimInfo.setError(f("common.analysisError", err));
            }
        }));
    }

    private void updateTrimSuggestion() {
        String ext = extension(trimInput.getText(), "mp4");
        trimLastSuggestion = suggest(trimOutput, trimLastSuggestion, trimInput.getText(), t("suffix.trim"), ext);
    }

    /** Affiche une image de la video au debut et a la fin de l'extrait choisi. */
    private void generateTrimPreviews() {
        if (trimInput == null || trimPreviewBox == null || binaries == null || binaries.ffmpeg() == null) {
            return;
        }
        String text = trimInput.getText() == null ? "" : trimInput.getText().trim();
        if (text.isEmpty()) {
            show(trimPreviewBox, false);
            return;
        }
        Path input;
        try {
            input = Path.of(text);
        } catch (RuntimeException e) {
            show(trimPreviewBox, false);
            return;
        }
        if (!Files.isRegularFile(input)) {
            show(trimPreviewBox, false);
            return;
        }
        double start = CommandBuilder.parseTimeSeconds(trimStart == null ? "0" : trimStart.getText());
        if (start < 0) {
            start = 0;
        }
        double end = -1;
        if (trimEnd != null && trimEnd.getText() != null && !trimEnd.getText().isBlank()) {
            end = CommandBuilder.parseTimeSeconds(trimEnd.getText());
        }
        if (end <= start) {
            double dur = CommandBuilder.parseTimeSeconds(trimDuration == null ? "" : trimDuration.getText());
            end = dur > 0 ? start + dur : -1;
        }
        String key = input + "|" + start + "|" + end;
        if (key.equals(trimPreviewKey)) {
            return;
        }
        trimPreviewKey = key;
        FfmpegLocator.Binaries bin = binaries;
        double startAt = start;
        double endAt = end > start ? Math.max(start, end - 0.5) : -1;
        probePool.submit(() -> {
            try {
                Path out1 = Files.createTempFile("turboffmpeg-trim-a", ".png");
                out1.toFile().deleteOnExit();
                Path t1 = ProbeService.thumbnailAt(bin.ffmpeg(), input, out1, 400, startAt);
                if (t1 != null) {
                    Image img1 = new Image(t1.toUri().toString(), 400, 0, true, true);
                    Platform.runLater(() -> {
                        if (key.equals(trimPreviewKey) && trimThumbStart != null) {
                            trimThumbStart.setImage(img1);
                            show(trimPreviewBox, true);
                        }
                    });
                }
                if (endAt > startAt) {
                    Path out2 = Files.createTempFile("turboffmpeg-trim-b", ".png");
                    out2.toFile().deleteOnExit();
                    Path t2 = ProbeService.thumbnailAt(bin.ffmpeg(), input, out2, 400, endAt);
                    if (t2 != null) {
                        Image img2 = new Image(t2.toUri().toString(), 400, 0, true, true);
                        Platform.runLater(() -> {
                            if (key.equals(trimPreviewKey) && trimThumbEnd != null) {
                                trimThumbEnd.setImage(img2);
                                show(trimPreviewBox, true);
                            }
                        });
                    }
                }
            } catch (Exception ignored) {
                // Apercu indisponible.
            }
        });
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
                t("audio.mode.convert"),
                t("audio.mode.extract"),
                t("audio.mode.normalize"),
                t("audio.mode.replace"),
                t("audio.mode.add"));
        audioMode.getSelectionModel().select(AUDIO_CONVERT);

        // Convertir (fichier audio ou video vers un format audio)
        audioConvInput = new TextField();
        audioConvInput.setPromptText(t("audio.prompt.extractInput"));
        audioConvOutput = new TextField();
        audioConvOutput.setPromptText(t("convert.prompt.output"));
        audioConvFormat = new ComboBox<>();
        audioConvFormat.getItems().setAll(CommandBuilder.EXTRACT_FORMATS);
        audioConvFormat.setValue("mp3");
        audioConvFormat.setOnAction(e -> updateAudioConvSuggestion());
        HBox audioConvInputRow = fileRow(audioConvInput, t("common.browse"), false,
                file -> setAudioConvInput(file.toPath()));
        audioConvBrowseButton = lastBrowseButton;
        audioConvBox = new VBox(10,
                row(t("common.source"), audioConvInputRow),
                row(t("audio.format"), audioConvFormat),
                row(t("common.output"), fileRow(audioConvOutput, t("common.saveAs"), true,
                        file -> audioConvOutput.setText(file.getAbsolutePath()))));

        // Extraire
        extractInput = new TextField();
        extractInput.setPromptText(t("audio.prompt.extractInput"));
        extractOutput = new TextField();
        extractOutput.setPromptText(t("audio.prompt.extractOutput"));
        extractFormat = new ComboBox<>();
        extractFormat.getItems().setAll(CommandBuilder.EXTRACT_FORMATS);
        extractFormat.setValue("mp3");
        extractFormat.setOnAction(e -> updateExtractSuggestion());
        HBox extractInputRow = fileRow(extractInput, t("common.browse"), false, file -> setExtractInput(file.toPath()));
        extractBrowseButton = lastBrowseButton;
        extractBox = new VBox(10,
                row(t("common.source"), extractInputRow),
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
        lufsLabel.getStyleClass().add("value-badge");
        lufsSlider.valueProperty().addListener((o, a, b) -> lufsLabel.setText(lufsText(b.doubleValue())));
        Region lufsSpacer = new Region();
        HBox.setHgrow(lufsSpacer, Priority.ALWAYS);
        Label lufsLower = new Label(t("lufs.lower"));
        Label lufsHigher = new Label(t("lufs.higher"));
        lufsLower.getStyleClass().add("slider-scale");
        lufsHigher.getStyleClass().add("slider-scale");
        HBox lufsScale = new HBox(lufsLower, lufsSpacer, lufsHigher);
        lufsScale.setPrefWidth(220);
        lufsScale.setMaxWidth(220);
        VBox lufsBlock = new VBox(4, new HBox(10, lufsSlider, lufsLabel), lufsScale);
        HBox normInputRow = fileRow(normInput, t("common.browse"), false, file -> setNormInput(file.toPath()));
        normBrowseButton = lastBrowseButton;
        normalizeBox = new VBox(10,
                row(t("common.source"), normInputRow),
                row(t("audio.target"), lufsBlock),
                row(t("common.output"), fileRow(normOutput, t("common.saveAs"), true,
                        file -> normOutput.setText(file.getAbsolutePath()))));

        // Remplacer
        replaceVideo = new TextField();
        replaceVideo.setPromptText(t("audio.prompt.replaceVideo"));
        replaceAudio = new TextField();
        replaceAudio.setPromptText(t("audio.prompt.replaceAudio"));
        replaceOutput = new TextField();
        replaceOutput.setPromptText(t("audio.prompt.replaceOutput"));
        HBox replaceVideoRow = fileRow(replaceVideo, t("common.chooseVideo"), false, file -> setReplaceVideoInput(file.toPath()));
        replaceBrowseButton = lastBrowseButton;
        replaceBox = new VBox(10,
                row(t("audio.video"), replaceVideoRow),
                row(t("audio.newAudio"), fileRow(replaceAudio, t("common.chooseAudio"), false, file -> {
                    replaceAudio.setText(file.getAbsolutePath());
                })),
                row(t("common.output"), fileRow(replaceOutput, t("common.saveAs"), true,
                        file -> replaceOutput.setText(file.getAbsolutePath()))));

        // Ajouter une piste audio depuis une autre video (sans reencodage)
        audioAddVideo = new TextField();
        audioAddVideo.setPromptText(t("audio.prompt.replaceVideo"));
        audioAddSource = new TextField();
        audioAddSource.setPromptText(t("audio.prompt.addSource"));
        audioAddTrack = new ComboBox<>();
        audioAddTrack.setPromptText(t("audio.prompt.addTrack"));
        audioAddTrack.setMaxWidth(Double.MAX_VALUE);
        audioAddTrack.setDisable(true);
        audioAddLanguage = new TextField("fra");
        audioAddTitle = new TextField();
        audioAddTitle.setPromptText(t("subs.prompt.title"));
        audioAddOutput = new TextField();
        audioAddOutput.setPromptText(t("convert.prompt.output"));
        HBox addVideoRow = fileRow(audioAddVideo, t("common.chooseVideo"), false, file -> {
            audioAddVideo.setText(file.toString());
            updateAudioAddSuggestion();
        });
        HBox addSourceRow = fileRow(audioAddSource, t("common.chooseVideo"), false, file -> setAudioAddSource(file.toPath()));
        audioAddBrowseButton = lastBrowseButton;
        audioAddVideo.textProperty().addListener((o, a, b) -> updateAudioAddSuggestion());
        Label addHint = new Label(t("audio.add.hint"));
        addHint.getStyleClass().add("hint");
        addHint.setWrapText(true);
        audioAddBox = new VBox(10,
                row(t("audio.add.video"), addVideoRow),
                row(t("audio.add.source"), addSourceRow),
                row(t("audio.add.track"), audioAddTrack),
                row(t("subs.lang"), audioAddLanguage),
                row(t("subs.trackTitle"), audioAddTitle),
                row(t("common.output"), fileRow(audioAddOutput, t("common.saveAs"), true,
                        file -> audioAddOutput.setText(file.getAbsolutePath()))),
                addHint);

        audioInfo = new MessageBar();
        audioInfo.setMessage(t("audio.info.idle"), "info");

        VBox modeBox = new VBox(10, row(t("audio.action"), audioMode), audioConvBox, extractBox, normalizeBox,
                replaceBox, audioAddBox, audioInfo);
        audioMode.setOnAction(e -> onAudioModeChanged());
        onAudioModeChanged();

        return new VBox(14, card(t("audio.title"), modeBox));
    }

    private void onAudioModeChanged() {
        int mode = audioMode.getSelectionModel().getSelectedIndex();
        show(audioConvBox, mode == AUDIO_CONVERT);
        show(extractBox, mode == AUDIO_EXTRACT);
        show(normalizeBox, mode == AUDIO_NORMALIZE);
        show(replaceBox, mode == AUDIO_REPLACE);
        show(audioAddBox, mode == AUDIO_ADD);
        if (mode == AUDIO_ADD) {
            audioInfo.setMessage(t("audio.info.add"), "info");
            activeOutput = audioAddOutput;
        } else if (mode == AUDIO_REPLACE) {
            audioInfo.setMessage(t("audio.info.replace"), "info");
            activeOutput = replaceOutput;
        } else if (mode == AUDIO_NORMALIZE) {
            audioInfo.setMessage(t("audio.info.normalize"), "info");
            activeOutput = normOutput;
        } else if (mode == AUDIO_CONVERT) {
            audioInfo.setMessage(t("audio.info.convert"), "info");
            activeOutput = audioConvOutput;
        } else {
            audioInfo.setMessage(t("audio.info.extract"), "info");
            activeOutput = extractOutput;
        }
        refreshPlannedOutput();
    }

    private void setAudioConvInput(Path file) {
        if (audioConvInput == null) {
            return;
        }
        audioConvInput.setText(file.toString());
        updateAudioConvSuggestion();
    }

    private void updateAudioConvSuggestion() {
        String fmt = audioConvFormat == null || audioConvFormat.getValue() == null
                ? "mp3" : audioConvFormat.getValue();
        audioConvLastSuggestion = suggest(audioConvOutput, audioConvLastSuggestion, audioConvInput.getText(),
                t("suffix.convert"), fmt);
    }

    private void setExtractInput(Path file) {
        if (extractInput == null) {
            return;
        }
        extractInput.setText(file.toString());
        probeAsync(file, null, null);
        updateExtractSuggestion();
    }

    private void setNormInput(Path file) {
        if (normInput == null) {
            return;
        }
        normInput.setText(file.toString());
        updateNormSuggestion();
    }

    private void setReplaceVideoInput(Path file) {
        if (replaceVideo == null) {
            return;
        }
        replaceVideo.setText(file.toString());
        updateReplaceSuggestion();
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
        replaceLastSuggestion = suggest(replaceOutput, replaceLastSuggestion, replaceVideo.getText(), t("suffix.replace"), ext);
    }

    private void updateAudioAddSuggestion() {
        if (audioAddOutput == null || audioAddVideo == null) {
            return;
        }
        audioAddLastSuggestion = suggest(audioAddOutput, audioAddLastSuggestion, audioAddVideo.getText(),
                t("suffix.audioAdd"), "mkv");
    }

    /** Charge la seconde video et liste ses pistes audio. */
    private void setAudioAddSource(Path file) {
        if (audioAddSource == null || audioAddTrack == null) {
            return;
        }
        audioAddSource.setText(file.toString());
        audioAddTrack.getItems().clear();
        audioAddTrack.setDisable(true);
        audioAddSourceAudioCount = 0;
        probeAsync(file, info -> Platform.runLater(() -> {
            if (audioAddTrack == null) {
                return;
            }
            List<String> items = new ArrayList<>();
            int n = 0;
            for (MediaInfo.Stream s : info.audios()) {
                n++;
                items.add(trackLabel(n, s));
            }
            audioAddSourceAudioCount = n;
            audioAddTrack.getItems().setAll(items);
            if (!items.isEmpty()) {
                audioAddTrack.getSelectionModel().selectFirst();
                audioAddTrack.setDisable(false);
            } else if (audioInfo != null) {
                audioInfo.setError(t("audio.noAudioTracks"));
            }
        }), err -> Platform.runLater(() -> {
            if (audioInfo != null) {
                audioInfo.setError(f("common.analysisError", err));
            }
        }));
    }

    /** Nombre de pistes audio d'une video (probe si besoin). */
    private int audioCountFor(Path video) {
        MediaInfo info = probeCache.get(video);
        if ((info == null || info.audios().isEmpty()) && binaries != null && binaries.ffprobe() != null) {
            try {
                info = ProbeService.probe(binaries.ffprobe(), video);
                probeCache.put(video, info);
            } catch (Exception ignored) {
                // Piste audio : compteur 0 si analyse impossible.
            }
        }
        return info == null ? 0 : info.audios().size();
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
        subLanguage = new ComboBox<>();
        subLanguage.getItems().setAll("", "fra", "eng", "spa", "deu", "ita", "por", "nld", "ara", "jpn", "tur");
        subLanguage.setValue("fra");
        subLanguage.setEditable(true);
        subTitle = new TextField();
        subTitle.setPromptText(t("subs.prompt.title"));
        subOffset = new TextField("0");
        subOffset.setPromptText(t("subs.offset.prompt"));
        subOffset.setPrefWidth(110);
        subOffset.setMaxWidth(110);
        subStream = new ComboBox<>();
        subStream.setPromptText(t("subs.streamPrompt"));
        subRemoveTrack = new ComboBox<>();
        subRemoveTrack.setMaxWidth(Double.MAX_VALUE);
        subRemoveTrack.setPromptText(t("subs.remove.all"));
        subExtractAll = new CheckBox(t("subs.extract.all"));
        subInfo = new MessageBar();
        subInfo.setMessage(t("common.info.chooseVideo"), "info");

        HBox videoRow = fileRow(subVideo, t("common.chooseVideo"), false, file -> setSubVideoInput(file.toPath()));
        subBrowseButton = lastBrowseButton;
        HBox outputRow = fileRow(subOutput, t("common.saveAs"), true, file -> subOutput.setText(file.getAbsolutePath()));

        subFilesList = new ListView<>(subEntries);
        subFilesList.setPrefHeight(96);
        Label subFilesPlaceholder = new Label(t("subs.prompt.file"));
        subFilesPlaceholder.getStyleClass().add("hint");
        subFilesPlaceholder.setWrapText(true);
        subFilesList.setPlaceholder(subFilesPlaceholder);
        subFilesList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(SubtitleEntry entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null : entry.display());
            }
        });
        subAddFilesButton = new Button(t("subs.addFiles"));
        subAddFilesButton.getStyleClass().add("ghost");
        subAddFilesButton.setOnAction(e -> chooseSubtitleFiles());
        subRemoveFilesButton = new Button(t("subs.removeFile"));
        subRemoveFilesButton.getStyleClass().add("ghost");
        subRemoveFilesButton.setDisable(true);
        subRemoveFilesButton.setOnAction(e -> {
            int idx = subFilesList.getSelectionModel().getSelectedIndex();
            if (idx >= 0 && idx < subEntries.size()) {
                subEntries.remove(idx);
                if (!subEntries.isEmpty()) {
                    subFilesList.getSelectionModel().select(Math.min(idx, subEntries.size() - 1));
                } else {
                    syncSubEntryFields();
                }
            }
        });
        HBox subFilesButtons = new HBox(8, subAddFilesButton, subRemoveFilesButton);
        subFilesButtons.setAlignment(Pos.CENTER_LEFT);
        subFilesList.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> syncSubEntryFields());
        subLanguage.valueProperty().addListener((o, a, b) -> {
            if (!subEntryUpdating) {
                updateSelectedSubEntry();
            }
        });
        subLanguage.getEditor().textProperty().addListener((o, a, b) -> {
            if (!subEntryUpdating) {
                updateSelectedSubEntry();
            }
        });
        subTitle.textProperty().addListener((o, a, b) -> {
            if (!subEntryUpdating) {
                updateSelectedSubEntry();
            }
        });

        subFileBox = new VBox(10,
                label(t("subs.file")),
                subFilesList,
                subFilesButtons,
                row(t("subs.lang"), subLanguage),
                row(t("subs.trackTitle"), subTitle),
                row(t("subs.offset"), subOffset));
        subStreamRowNode = row(t("subs.stream"), subStream);
        subRemoveRowNode = row(t("subs.remove.track"), subRemoveTrack);
        subStreamBox = new VBox(10, subStreamRowNode, subRemoveRowNode, subExtractAll);

        // Import depuis Internet : OpenSubtitles si une cle API est renseignee, sinon MySubs.
        onlineQuery = new TextField();
        onlineQuery.setPromptText(t("subs.online.query"));
        onlineLanguage = new ComboBox<>();
        onlineLanguage.getItems().setAll(OnlineSubtitles.LANGUAGES);
        onlineLanguage.setConverter(new StringConverter<>() {
            @Override
            public String toString(String code) {
                return code == null ? "" : OnlineSubtitles.languageName(code, I18n.current());
            }

            @Override
            public String fromString(String text) {
                return text;
            }
        });
        String uiLang = I18n.current() == null ? "fr" : I18n.current().toLowerCase(Locale.ROOT);
        onlineLanguage.setValue(OnlineSubtitles.LANGUAGES.contains(uiLang) ? uiLang : "en");
        onlineLanguage.setPrefWidth(200);
        onlineResults = new ComboBox<>();
        onlineResults.setPromptText(t("subs.online.resultsPrompt"));
        onlineResults.setMaxWidth(Double.MAX_VALUE);
        onlineResults.setDisable(true);
        onlineResults.setConverter(new StringConverter<>() {
            @Override
            public String toString(OnlineSubtitles.Result r) {
                return r == null ? "" : r.label(I18n.current());
            }

            @Override
            public OnlineSubtitles.Result fromString(String text) {
                return null;
            }
        });
        onlineSearchButton = new Button(t("subs.online.search"));
        onlineSearchButton.getStyleClass().add("ghost");
        onlineSearchButton.setOnAction(e -> searchOnlineSubtitles());
        onlineImportButton = new Button(t("subs.online.import"));
        onlineImportButton.getStyleClass().add("ghost");
        onlineImportButton.setDisable(true);
        onlineImportButton.setOnAction(e -> importOnlineSubtitle());
        onlineResults.getSelectionModel().selectedItemProperty().addListener((o, old, sel) ->
                onlineImportButton.setDisable(sel == null || onlineSearchButton.isDisable()));
        HBox onlineButtons = new HBox(8, onlineSearchButton, onlineImportButton);
        onlineButtons.setAlignment(Pos.CENTER_LEFT);
        onlineInfo = new MessageBar();
        onlineInfo.setMessage(onlineInfoText(), "info");
        onlineBox = new VBox(10,
                label(t("subs.online.title")),
                row(t("subs.online.query"), onlineQuery),
                row(t("subs.online.lang"), onlineLanguage),
                onlineButtons,
                onlineResults,
                onlineInfo);

        VBox modeBox = new VBox(10,
                row(t("subs.action"), subMode),
                row(t("subs.prompt.video"), videoRow),
                subFileBox,
                onlineBox,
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

    private void setSubVideoInput(Path file) {
        if (subVideo == null) {
            return;
        }
        subVideo.setText(file.toString());
        setOnlineQueryFromVideo(file);
        updateSubSuggestion();
        subExistingCount = 0;
        probeAsync(file, info -> Platform.runLater(() -> {
            if (subInfo == null) {
                return;
            }
            subExistingCount = info.subtitles().size();
            subInfo.setMediaInfo(info, null);
            subStream.getItems().clear();
            List<String> removeItems = new ArrayList<>();
            removeItems.add(t("subs.remove.all"));
            int n = 0;
            for (MediaInfo.Stream s : info.subtitles()) {
                String label = f("subs.trackLabel", n + 1, s.codec())
                        + (s.language().isBlank() ? "" : " [" + s.language() + "]")
                        + (s.title().isBlank() ? "" : " " + s.title());
                subStream.getItems().add(label);
                removeItems.add(label);
                n++;
            }
            if (subRemoveTrack != null) {
                subRemoveTrack.getItems().setAll(removeItems);
                subRemoveTrack.getSelectionModel().selectFirst();
            }
            if (!subStream.getItems().isEmpty()) {
                subStream.getSelectionModel().selectLast();
            } else if (subMode.getSelectionModel().getSelectedIndex() == SUBS_EXTRACT) {
                subInfo.setMediaInfo(info, t("subs.noStreams"));
            }
            updateSubSuggestion();
        }), err -> Platform.runLater(() -> {
            if (subInfo != null) {
                subInfo.setError(f("common.analysisError", err));
            }
            updateSubSuggestion();
        }));
    }

    private void onSubModeChanged() {
        int mode = subMode.getSelectionModel().getSelectedIndex();
        if (mode == SUBS_BURN && subEntries.size() > 1) {
            subEntries.setAll(subEntries.get(0));
            if (subFilesList != null) {
                subFilesList.getSelectionModel().select(0);
            }
        }
        show(subFileBox, mode == SUBS_ADD || mode == SUBS_BURN);
        show(onlineBox, mode == SUBS_ADD || mode == SUBS_BURN);
        show(subStreamBox, mode == SUBS_EXTRACT || mode == SUBS_REMOVE);
        show(subStreamRowNode, mode == SUBS_EXTRACT);
        show(subRemoveRowNode, mode == SUBS_REMOVE);
        show(subExtractAll, mode == SUBS_EXTRACT);
        updateSubFileControls();
        if (mode == SUBS_EXTRACT) {
            subOutput.setPromptText(t("subs.prompt.outputExtract"));
        } else if (mode == SUBS_REMOVE) {
            subOutput.setPromptText(t("subs.prompt.outputRemove"));
        } else {
            subOutput.setPromptText(t("subs.prompt.output"));
        }
        activeOutput = subOutput;
        if (mode == SUBS_REMOVE && subVideo != null && subVideo.getText() != null && !subVideo.getText().isBlank()) {
            updateSubSuggestion();
        }
        refreshPlannedOutput();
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

    /** Remplit le titre de recherche a partir du nom de la video choisie. */
    private void setOnlineQueryFromVideo(Path file) {
        if (onlineQuery == null || file == null) {
            return;
        }
        String name = file.getFileName() == null ? "" : file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            name = name.substring(0, dot);
        }
        String cleaned = name.replaceAll("[._]+", " ").replaceAll("\\s+", " ").trim();
        if (!cleaned.isEmpty() && (onlineQuery.getText() == null || onlineQuery.getText().isBlank()
                || onlineQuery.getText().equals(onlineAutoQuery))) {
            onlineQuery.setText(cleaned);
        }
        onlineAutoQuery = cleaned;
        if (onlineResults != null) {
            onlineResults.getItems().clear();
            onlineResults.setDisable(true);
        }
        if (onlineImportButton != null) {
            onlineImportButton.setDisable(true);
        }
        if (onlineInfo != null) {
            onlineInfo.setMessage(onlineInfoText(), "info");
        }
    }

    private void searchOnlineSubtitles() {
        if (onlineQuery == null || onlineResults == null || onlineInfo == null) {
            return;
        }
        String query = onlineQuery.getText() == null ? "" : onlineQuery.getText().trim();
        if (query.isEmpty()) {
            onlineInfo.setError(t("subs.online.needQuery"));
            return;
        }
        String lang = onlineLanguage == null ? null : onlineLanguage.getValue();
        String key = config.openSubtitlesKey();
        ComboBox<OnlineSubtitles.Result> resultsBox = onlineResults;
        Button searchBtn = onlineSearchButton;
        Button importBtn = onlineImportButton;
        MessageBar info = onlineInfo;
        searchBtn.setDisable(true);
        importBtn.setDisable(true);
        resultsBox.setDisable(true);
        info.setMessage(t("subs.online.searching"), "info");
        Thread t = new Thread(() -> {
            try {
                List<OnlineSubtitles.Result> found = OnlineSubtitles.search(key, query, lang);
                Platform.runLater(() -> {
                    if (resultsBox != onlineResults || info != onlineInfo) {
                        return;
                    }
                    resultsBox.getItems().setAll(found);
                    searchBtn.setDisable(false);
                    if (found.isEmpty()) {
                        resultsBox.setDisable(true);
                        importBtn.setDisable(true);
                        info.setError(t("subs.online.none"));
                    } else {
                        resultsBox.setDisable(false);
                        resultsBox.getSelectionModel().selectFirst();
                        importBtn.setDisable(false);
                        info.setMessage(f("subs.online.found", found.size()), "ok");
                    }
                });
            } catch (Exception e) {
                String msg = e.getMessage() == null ? e.toString() : e.getMessage();
                Platform.runLater(() -> {
                    if (resultsBox != onlineResults || info != onlineInfo) {
                        return;
                    }
                    searchBtn.setDisable(false);
                    resultsBox.setDisable(true);
                    importBtn.setDisable(true);
                    info.setError(f("subs.online.searchError", msg));
                });
            }
        }, "subtitles-search");
        t.setDaemon(true);
        t.start();
    }

    private void importOnlineSubtitle() {
        if (onlineResults == null || onlineInfo == null) {
            return;
        }
        OnlineSubtitles.Result result = onlineResults.getValue();
        String videoText = subVideo == null || subVideo.getText() == null ? "" : subVideo.getText().trim();
        if (videoText.isEmpty() || result == null) {
            onlineInfo.setError(t("subs.online.needQuery"));
            return;
        }
        Path video;
        try {
            video = Path.of(videoText).toAbsolutePath().normalize();
        } catch (RuntimeException e) {
            onlineInfo.setError(t("subs.online.needQuery"));
            return;
        }
        if (!Files.isRegularFile(video)) {
            onlineInfo.setError(t("subs.online.needQuery"));
            return;
        }
        String name = video.getFileName() == null ? "video" : video.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String langCode = result.language() == null || result.language().isBlank()
                ? (onlineLanguage == null ? "sub" : onlineLanguage.getValue()) : result.language();
        String safeLang = langCode == null ? "sub" : langCode.replaceAll("[^A-Za-z0-9-]", "");
        if (safeLang.isEmpty()) {
            safeLang = "sub";
        }
        Path dir = video.getParent();
        if (dir == null) {
            dir = video.toAbsolutePath().getParent();
        }
        Path destination = dir.resolve(base + "." + safeLang + ".srt");
        String key = config.openSubtitlesKey();
        Button searchBtn = onlineSearchButton;
        Button importBtn = onlineImportButton;
        MessageBar info = onlineInfo;
        searchBtn.setDisable(true);
        importBtn.setDisable(true);
        info.setMessage(t("subs.online.downloading"), "info");
        String finalSafeLang = safeLang;
        Thread t = new Thread(() -> {
            try {
                OnlineSubtitles.download(result, key, destination);
                Platform.runLater(() -> {
                    if (info != onlineInfo) {
                        return;
                    }
                    searchBtn.setDisable(false);
                    importBtn.setDisable(false);
                    String iso = iso3(finalSafeLang);
                    String entryLang = iso == null ? finalSafeLang : iso;
                    String entryTitle = result.title() + (result.year() != null ? " (" + result.year() + ")" : "");
                    addSubtitleEntry(destination, entryLang, entryTitle);
                    updateSubSuggestion();
                    String done = f("subs.online.imported", destination.getFileName().toString());
                    info.setMessage(done, "ok");
                    setStatus(done, false, false);
                });
            } catch (Exception e) {
                String msg = e.getMessage() == null ? e.toString() : e.getMessage();
                Platform.runLater(() -> {
                    if (info != onlineInfo) {
                        return;
                    }
                    searchBtn.setDisable(false);
                    importBtn.setDisable(false);
                    info.setError(f("subs.online.error", msg));
                });
            }
        }, "subtitles-download");
        t.setDaemon(true);
        t.start();
    }

    private static String iso3(String code) {
        return switch (code == null ? "" : code.toLowerCase(Locale.ROOT)) {
            case "fr" -> "fra";
            case "en" -> "eng";
            case "es" -> "spa";
            case "pt" -> "por";
            case "it" -> "ita";
            case "de" -> "deu";
            case "nl" -> "nld";
            case "pl" -> "pol";
            case "ru" -> "rus";
            case "ar" -> "ara";
            case "tr" -> "tur";
            case "ja" -> "jpn";
            case "zh" -> "chi";
            case "ko" -> "kor";
            case "sv" -> "swe";
            case "da" -> "dan";
            case "fi" -> "fin";
            case "no" -> "nor";
            case "cs" -> "cze";
            case "hu" -> "hun";
            case "ro" -> "rum";
            case "el" -> "gre";
            case "he" -> "heb";
            case "hi" -> "hin";
            case "id" -> "ind";
            case "uk" -> "ukr";
            default -> null;
        };
    }

    private String onlineInfoText() {
        return config.openSubtitlesKey().isBlank()
                ? t("settings.opensubtitles.hint") : t("settings.opensubtitles.saved");
    }

    /** Ouvre un selecteur pour ajouter un ou plusieurs fichiers de sous-titres (sans limite). */
    private void chooseSubtitleFiles() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(t("subs.choose"));
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Sous-titres et archives",
                        "*.srt", "*.SRT", "*.ass", "*.ASS", "*.ssa", "*.SSA", "*.vtt", "*.VTT", "*.sub", "*.SUB",
                        "*.zip", "*.ZIP", "*.rar", "*.RAR", "*.7z", "*.7Z"),
                new FileChooser.ExtensionFilter("Tous les fichiers", "*.*"));
        javafx.stage.Window owner = getScene() == null ? null : getScene().getWindow();
        List<File> files = chooser.showOpenMultipleDialog(owner);
        if (files == null || files.isEmpty()) {
            return;
        }
        addSubtitleFiles(files);
    }

    /** Ajoute des fichiers de sous-titres ou le contenu des archives .zip / .rar / .7z. */
    private void addSubtitleFiles(List<File> files) {
        for (File f : files) {
            Path p = f.toPath();
            String name = f.getName() == null ? "" : f.getName();
            if (SubtitleArchive.isArchive(name)) {
                try {
                    List<Path> extracted = SubtitleArchive.extractSubtitles(p, null);
                    for (Path sub : extracted) {
                        String subName = sub.getFileName() == null ? "" : sub.getFileName().toString();
                        addSubtitleEntry(sub, guessSubLanguage(subName), "");
                    }
                } catch (IOException e) {
                    if (subInfo != null) {
                        subInfo.setError(f("subs.archiveError", name, e.getMessage() == null ? e.toString() : e.getMessage()));
                    }
                }
            } else if (CommandBuilder.isTextSubtitle(name)) {
                addSubtitleEntry(p, guessSubLanguage(name), "");
            } else if (subInfo != null) {
                subInfo.setError(f("subs.notSubtitle", name));
            }
        }
    }

    /** Ajoute un fichier de sous-titres a la liste (sans limite). En mode Bruler, seul le premier est garde. */
    private void addSubtitleEntry(Path file, String language, String title) {
        if (file == null || subFilesList == null) {
            return;
        }
        SubtitleEntry entry = new SubtitleEntry(file.toAbsolutePath().normalize(),
                language == null ? "" : language.trim(), title == null ? "" : title.trim());
        int mode = subMode == null ? -1 : subMode.getSelectionModel().getSelectedIndex();
        if (mode == SUBS_BURN && !subEntries.isEmpty()) {
            subEntries.set(0, entry);
            subFilesList.getSelectionModel().select(0);
        } else {
            subEntries.add(entry);
            subFilesList.getSelectionModel().select(entry);
        }
        syncSubEntryFields();
    }

    private void syncSubEntryFields() {
        SubtitleEntry sel = subFilesList == null ? null : subFilesList.getSelectionModel().getSelectedItem();
        if (subLanguage != null && subTitle != null) {
            subEntryUpdating = true;
            try {
                String lang = sel == null ? "" : (sel.language == null ? "" : sel.language);
                subLanguage.setValue(lang);
                subLanguage.getEditor().setText(lang);
                subTitle.setText(sel == null ? "" : (sel.title == null ? "" : sel.title));
            } finally {
                subEntryUpdating = false;
            }
        }
        updateSubFileControls();
    }

    private void updateSelectedSubEntry() {
        if (subFilesList == null) {
            return;
        }
        SubtitleEntry sel = subFilesList.getSelectionModel().getSelectedItem();
        if (sel == null) {
            return;
        }
        String lang = subLanguage.getEditor().getText();
        if ((lang == null || lang.isBlank()) && subLanguage.getValue() != null) {
            lang = subLanguage.getValue();
        }
        sel.language = lang == null ? "" : lang.trim();
        sel.title = subTitle.getText() == null ? "" : subTitle.getText().trim();
        subFilesList.refresh();
        updateSubFileControls();
    }

    private void updateSubFileControls() {
        if (subFilesList == null) {
            return;
        }
        boolean hasSel = subFilesList.getSelectionModel().getSelectedItem() != null;
        boolean burn = subMode != null && subMode.getSelectionModel().getSelectedIndex() == SUBS_BURN;
        if (subAddFilesButton != null) {
            subAddFilesButton.setDisable(burn && subEntries.size() >= 1);
        }
        if (subRemoveFilesButton != null) {
            subRemoveFilesButton.setDisable(!hasSel);
        }
        if (subLanguage != null) {
            subLanguage.setDisable(!hasSel);
        }
        if (subTitle != null) {
            subTitle.setDisable(!hasSel);
        }
    }

    private String defaultSubLanguage() {
        String ui = I18n.current() == null ? "fr" : I18n.current().toLowerCase(Locale.ROOT);
        String iso = iso3(ui);
        return iso == null ? "eng" : iso;
    }

    /** Devine la langue depuis le nom du fichier (ex. film.fr.srt, film.english.srt). */
    private String guessSubLanguage(String fileName) {
        String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        String[][] map = {
                {"fra", "fr", "french", "francais", "vf", "vff", "truefrench"},
                {"eng", "en", "english"},
                {"spa", "es", "spanish", "espanol"},
                {"deu", "de", "german"},
                {"ita", "it", "italian"},
                {"por", "pt", "portuguese"},
                {"nld", "nl", "dutch"},
                {"ara", "ar", "arabic"},
                {"tur", "tr", "turkish"},
                {"jpn", "ja", "japanese"},
                {"chi", "zh", "chinese"},
                {"kor", "ko", "korean"},
                {"rus", "ru", "russian"},
                {"pol", "pl", "polish"},
                {"swe", "sv", "swedish"},
                {"dan", "da", "danish"},
                {"fin", "fi", "finnish"},
                {"nor", "no", "norwegian"},
                {"cze", "cs", "czech"},
                {"hun", "hu", "hungarian"},
                {"rum", "ro", "romanian"},
                {"gre", "el", "greek"},
                {"heb", "he", "hebrew"},
                {"hin", "hi", "hindi"},
                {"ind", "id", "indonesian"},
                {"ukr", "uk", "ukrainian"}
        };
        String[] tokens = lower.replaceAll("[^a-z0-9]+", " ").trim().split("\\s+");
        for (String[] row : map) {
            for (int k = 1; k < row.length; k++) {
                for (String tok : tokens) {
                    if (tok.equals(row[k])) {
                        return row[0];
                    }
                }
            }
        }
        return defaultSubLanguage();
    }

    // ---------- Page Traitement par lots ----------

    private static final class BatchItem {
        final Path input;
        String status;
        int percent;
        Path output;

        BatchItem(Path input, String status) {
            this.input = input;
            this.status = status;
        }
    }

    private Node buildBatchPage() {
        batchList = new ListView<>(batchItems);
        batchList.setPrefHeight(180);
        batchList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(BatchItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.input.getFileName() + "  —  " + item.status);
                }
            }
        });
        batchCount = new Label();
        updateBatchCount();
        Button add = new Button(t("batch.add"));
        add.getStyleClass().add("ghost");
        add.setGraphic(Icons.icon(Icons.FILE, 15));
        add.setOnAction(e -> chooseBatchFiles());
        Button remove = new Button(t("batch.remove"));
        remove.getStyleClass().add("ghost");
        remove.setOnAction(e -> {
            if (batchRunning) {
                return;
            }
            BatchItem sel = batchList.getSelectionModel().getSelectedItem();
            if (sel != null) {
                batchItems.remove(sel);
                updateBatchCount();
                saveBatchState();
            }
        });
        Button clear = new Button(t("batch.clear"));
        clear.getStyleClass().add("ghost");
        clear.setOnAction(e -> {
            if (!batchRunning) {
                batchItems.clear();
                updateBatchCount();
                saveBatchState();
            }
        });
        HBox buttons = new HBox(8, add, remove, clear);
        buttons.setAlignment(Pos.CENTER_LEFT);
        VBox filesCard = card(t("batch.card.files"), batchList, buttons, batchCount);

        batchContainer = new ComboBox<>();
        batchContainer.getItems().setAll(CommandBuilder.CONTAINERS);
        batchContainer.setValue("mp4");
        batchVideoCodec = new ComboBox<>();
        batchVideoCodec.getItems().setAll(CommandBuilder.videoCodecsFor("mp4"));
        batchVideoCodec.setValue("libx264");
        batchAudioCodec = new ComboBox<>();
        batchAudioCodec.getItems().setAll(CommandBuilder.audioCodecsFor("mp4"));
        batchAudioCodec.setValue("aac");
        batchPresetBox = new ComboBox<>();
        batchPresetBox.setMaxWidth(Double.MAX_VALUE);
        refreshBatchPresetBox();
        batchPresetBox.setOnAction(e -> applyBatchPreset());
        batchContainer.setOnAction(e -> {
            applyContainerCodecs(batchContainer.getValue(), batchVideoCodec,
                    batchAudioCodec, CommandBuilder.isAudioContainer(batchContainer.getValue()));
            saveBatchState();
        });
        batchVideoCodec.setOnAction(e -> saveBatchState());
        batchAudioCodec.setOnAction(e -> saveBatchState());
        batchCrf = new Slider(0, 51, 23);
        batchCrf.setPrefWidth(220);
        batchCrfLabel = new Label(crfText(23));
        batchCrfLabel.getStyleClass().add("value-badge");
        batchCrf.valueProperty().addListener((o, a, b) -> {
            batchCrfLabel.setText(crfText((int) Math.round(b.doubleValue())));
            saveBatchState();
        });

        batchSameFolder = new CheckBox(t("batch.sameFolder"));
        batchSameFolder.setSelected(true);
        batchFolder = new TextField();
        batchFolder.setPromptText(t("batch.folder"));
        batchFolder.setDisable(true);
        Button chooseDir = new Button(t("batch.chooseFolder"));
        chooseDir.getStyleClass().add("ghost");
        chooseDir.setDisable(true);
        batchSameFolder.selectedProperty().addListener((o, a, b) -> {
            batchFolder.setDisable(b);
            chooseDir.setDisable(b);
            saveBatchState();
        });
        batchFolder.textProperty().addListener((o, a, b) -> saveBatchState());
        chooseDir.setOnAction(e -> chooseBatchFolder());
        HBox folderRow = new HBox(8, batchFolder, chooseDir);
        HBox.setHgrow(batchFolder, Priority.ALWAYS);
        VBox folderBox = new VBox(6, batchSameFolder, folderRow);

        batchHardware = new CheckBox();
        batchHardware.setDisable(true);
        batchHardware.setTooltip(new Tooltip(t("convert.hardware.none")));
        applyHardwareToCheckBox(batchHardware);

        GridPane grid = formGrid();
        int r = 0;
        addRow(grid, r++, t("batch.preset"), batchPresetBox);
        addRow(grid, r++, t("convert.format"), batchContainer);
        addRow(grid, r++, t("convert.vcodec"), batchVideoCodec);
        VBox crfBlock = new VBox(4, new HBox(10, batchCrf, batchCrfLabel));
        addRow(grid, r++, t("convert.quality"), crfBlock, t("convert.quality.tip"));
        batchCrf.setTooltip(new Tooltip(t("convert.quality.tip")));
        addRow(grid, r++, t("convert.acodec"), batchAudioCodec);
        addRow(grid, r++, t("batch.folder"), folderBox);
        grid.add(batchHardware, 0, r++, 2, 1);

        Label hint = new Label(t("batch.hint"));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        VBox settingsCard = card(t("settings.title"), grid, hint);
        loadBatchState();
        return new VBox(16, filesCard, settingsCard);
    }

    private void refreshBatchPresetBox() {
        if (batchPresetBox == null) {
            return;
        }
        List<String> names = new ArrayList<>();
        names.add(t("preset.none"));
        for (PresetStore.Preset p : presets.list()) {
            names.add(p.name());
        }
        batchPresetBox.getItems().setAll(names);
        batchPresetBox.getSelectionModel().selectFirst();
    }

    /** Applique un prereglage enregistre aux reglages du traitement par lots. */
    private void applyBatchPreset() {
        if (batchPresetBox == null) {
            return;
        }
        int idx = batchPresetBox.getSelectionModel().getSelectedIndex();
        if (idx <= 0) {
            return;
        }
        List<PresetStore.Preset> all = presets.list();
        if (idx - 1 >= all.size()) {
            return;
        }
        PresetStore.Preset p = all.get(idx - 1);
        if (p.container() != null && CommandBuilder.CONTAINERS.contains(p.container())) {
            batchContainer.setValue(p.container());
            applyContainerCodecs(p.container(), batchVideoCodec, batchAudioCodec,
                    CommandBuilder.isAudioContainer(p.container()));
        }
        if (p.videoCodec() != null && batchVideoCodec.getItems().contains(p.videoCodec())) {
            batchVideoCodec.setValue(p.videoCodec());
        }
        if (p.audioCodec() != null && batchAudioCodec.getItems().contains(p.audioCodec())) {
            batchAudioCodec.setValue(p.audioCodec());
        }
        batchCrf.setValue(p.crf());
        saveBatchState();
    }

    private Path batchStateFile() {
        return config.dir().resolve("batch.properties");
    }

    /** Enregistre la file et les reglages du traitement par lots pour le prochain demarrage. */
    private void saveBatchState() {
        if (batchContainer == null || batchVideoCodec == null || batchAudioCodec == null || batchCrf == null
                || batchSameFolder == null || batchFolder == null) {
            return;
        }
        try {
            Files.createDirectories(config.dir());
            java.util.Properties p = new java.util.Properties();
            p.setProperty("container", batchContainer.getValue() == null ? "mp4" : batchContainer.getValue());
            p.setProperty("vcodec", batchVideoCodec.getValue() == null ? "" : batchVideoCodec.getValue());
            p.setProperty("acodec", batchAudioCodec.getValue() == null ? "" : batchAudioCodec.getValue());
            p.setProperty("crf", String.valueOf((int) Math.round(batchCrf.getValue())));
            p.setProperty("sameFolder", String.valueOf(batchSameFolder.isSelected()));
            p.setProperty("folder", batchFolder.getText() == null ? "" : batchFolder.getText().trim());
            p.setProperty("count", String.valueOf(batchItems.size()));
            for (int i = 0; i < batchItems.size(); i++) {
                p.setProperty("file." + i, batchItems.get(i).input.toString());
            }
            try (java.io.Writer w = Files.newBufferedWriter(batchStateFile(), java.nio.charset.StandardCharsets.UTF_8)) {
                p.store(w, "TurboFFMPEG batch");
            }
        } catch (IOException ignored) {
            // Sauvegarde best-effort.
        }
    }

    /** Restaure la file et les reglages du traitement par lots (une seule fois). */
    private void loadBatchState() {
        if (batchStateLoaded || batchContainer == null) {
            return;
        }
        batchStateLoaded = true;
        Path f = batchStateFile();
        if (!Files.isRegularFile(f)) {
            return;
        }
        java.util.Properties p = new java.util.Properties();
        try (java.io.Reader r = Files.newBufferedReader(f, java.nio.charset.StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            return;
        }
        String container = p.getProperty("container", "mp4");
        if (CommandBuilder.CONTAINERS.contains(container)) {
            batchContainer.setValue(container);
            applyContainerCodecs(container, batchVideoCodec, batchAudioCodec,
                    CommandBuilder.isAudioContainer(container));
        }
        String vc = p.getProperty("vcodec", "");
        if (!vc.isBlank() && batchVideoCodec.getItems().contains(vc)) {
            batchVideoCodec.setValue(vc);
        }
        String ac = p.getProperty("acodec", "");
        if (!ac.isBlank() && batchAudioCodec.getItems().contains(ac)) {
            batchAudioCodec.setValue(ac);
        }
        try {
            double crf = Double.parseDouble(p.getProperty("crf", "23"));
            batchCrf.setValue(Math.max(0, Math.min(51, crf)));
        } catch (NumberFormatException ignored) {
            // Valeur par defaut conservee.
        }
        boolean same = !"false".equalsIgnoreCase(p.getProperty("sameFolder", "true"));
        batchSameFolder.setSelected(same);
        batchFolder.setText(p.getProperty("folder", ""));
        int count = 0;
        try {
            count = Integer.parseInt(p.getProperty("count", "0"));
        } catch (NumberFormatException ignored) {
            count = 0;
        }
        for (int i = 0; i < count; i++) {
            String path = p.getProperty("file." + i, "");
            if (path.isBlank()) {
                continue;
            }
            try {
                Path fp = Path.of(path).toAbsolutePath().normalize();
                boolean exists = batchItems.stream().anyMatch(it -> it.input.equals(fp));
                if (!exists && Files.isRegularFile(fp)) {
                    batchItems.add(new BatchItem(fp, t("batch.status.waiting")));
                }
            } catch (RuntimeException ignored) {
                // Chemin invalide ignore.
            }
        }
        updateBatchCount();
        if (batchList != null) {
            batchList.refresh();
        }
    }

    private void updateBatchCount() {
        if (batchCount != null) {
            batchCount.setText(f("batch.count", batchItems.size()));
        }
    }

    private void chooseBatchFiles() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(t("batch.add"));
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(t("filter.media"),
                        "*.mp4", "*.mkv", "*.mov", "*.avi", "*.webm", "*.flv", "*.ts", "*.m4v", "*.3gp",
                        "*.wmv", "*.mpg", "*.mp3", "*.wav", "*.flac", "*.aac", "*.m4a", "*.ogg", "*.opus",
                        "*.wma", "*.aiff"),
                new FileChooser.ExtensionFilter(t("filter.all"), "*.*"));
        if (!batchItems.isEmpty()) {
            Path parent = batchItems.get(0).input.getParent();
            if (parent != null && Files.isDirectory(parent)) {
                chooser.setInitialDirectory(parent.toFile());
            }
        }
        List<File> chosen = chooser.showOpenMultipleDialog(getScene() == null ? null : getScene().getWindow());
        if (chosen != null) {
            addBatchFiles(chosen);
        }
    }

    private void chooseBatchFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(t("batch.chooseFolder"));
        String current = batchFolder.getText() == null ? "" : batchFolder.getText().trim();
        if (!current.isEmpty()) {
            Path p = Path.of(current);
            if (Files.isDirectory(p)) {
                chooser.setInitialDirectory(p.toFile());
            }
        }
        File dir = chooser.showDialog(getScene() == null ? null : getScene().getWindow());
        if (dir != null) {
            batchFolder.setText(dir.getAbsolutePath());
        }
    }

    private void addBatchFiles(List<File> files) {
        if (files == null) {
            return;
        }
        boolean added = false;
        for (File f : files) {
            if (f == null || !f.isFile()) {
                continue;
            }
            Path p = f.toPath().toAbsolutePath().normalize();
            boolean exists = batchItems.stream().anyMatch(it -> it.input.equals(p));
            if (!exists) {
                batchItems.add(new BatchItem(p, t("batch.status.waiting")));
                added = true;
            }
        }
        if (added) {
            updateBatchCount();
            if (batchList != null) {
                batchList.refresh();
            }
            saveBatchState();
        }
    }

    private void runBatch() {
        if (batchRunning) {
            return;
        }
        if (batchItems.isEmpty()) {
            setStatus(t("batch.empty"), true);
            return;
        }
        boolean same = batchSameFolder.isSelected();
        String folderText = batchFolder.getText() == null ? "" : batchFolder.getText().trim();
        Path outDir = null;
        if (!same) {
            if (folderText.isEmpty()) {
                setStatus(t("error.needOutput"), true);
                return;
            }
            outDir = Path.of(folderText).toAbsolutePath().normalize();
            if (!Files.isDirectory(outDir)) {
                setStatus(f("error.outputParent", outDir), true);
                return;
            }
        }
        batchRunContainer = batchContainer.getValue();
        batchRunVideoCodec = batchVideoCodec.getValue();
        batchRunAudioCodec = batchAudioCodec.getValue();
        batchRunCrf = (int) Math.round(batchCrf.getValue());
        batchRunSameFolder = same;
        batchRunFolder = outDir == null ? null : outDir.toString();
        batchRunHardware = batchHardware != null && batchHardware.isSelected() && hardware != null
                ? hardware.codec() : null;
        batchSuccess = 0;
        batchFailed = 0;
        batchIndex = -1;
        batchRunning = true;
        cancelRequested = false;
        updateQueueUi();
        for (BatchItem it : batchItems) {
            it.status = t("batch.status.waiting");
            it.percent = 0;
            it.output = null;
        }
        if (batchList != null) {
            batchList.refresh();
        }
        saveBatchState();
        logArea.clear();
        runBatchNext();
    }

    private void runBatchNext() {
        if (!batchRunning) {
            return;
        }
        BatchItem next = null;
        int nextIndex = -1;
        for (int i = batchIndex + 1; i < batchItems.size(); i++) {
            next = batchItems.get(i);
            nextIndex = i;
            break;
        }
        if (next == null) {
            batchRunning = false;
            activeBatchItem = null;
            updateQueueUi();
            setStatus(f("batch.complete", batchSuccess, batchFailed), batchFailed > 0);
            return;
        }
        batchIndex = nextIndex;
        final BatchItem item = next;
        activeBatchItem = item;
        item.status = t("status.starting");
        if (batchList != null) {
            batchList.refresh();
        }
        Path input = item.input;
        Path dir = batchRunSameFolder || batchRunFolder == null || batchRunFolder.isBlank()
                ? input.getParent() : Path.of(batchRunFolder);
        String name = input.getFileName() == null ? "output" : input.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        Path output = dir.resolve(base + t("suffix.convert") + "." + batchRunContainer);
        item.output = output;
        String container = batchRunContainer;
        String vcodec = batchRunVideoCodec;
        String acodec = batchRunAudioCodec;
        int crf = batchRunCrf;
        String hw = batchRunHardware;
        boolean useHw = hw != null;
        startJob(input, output,
                () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                        input, output, container, vcodec, acodec, crf, "auto", "auto", "192k", false,
                        null, null, hw, CommandBuilder.FilterSpec.NONE)),
                useHw ? () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                        input, output, container, vcodec, acodec, crf, "auto", "auto", "192k", false,
                        null, null, null, CommandBuilder.FilterSpec.NONE)) : null,
                result -> {
                    activeBatchItem = null;
                    if (result.success()) {
                        item.status = t("batch.status.done");
                        item.percent = 100;
                        batchSuccess++;
                    } else if (result.cancelled()) {
                        item.status = t("batch.status.cancelled");
                        item.percent = 0;
                        batchRunning = false;
                    } else {
                        item.status = t("batch.status.failed");
                        item.percent = 0;
                        batchFailed++;
                    }
                    if (batchList != null) {
                        batchList.refresh();
                    }
                    if (result.cancelled()) {
                        updateQueueUi();
                        setStatus(t("status.cancelled"), true, false);
                    } else {
                        runBatchNext();
                    }
                });
    }

    // ------------------------------------------------------------------
    // Exécution
    // ------------------------------------------------------------------

    public void runCurrentPage() {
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
            case BATCH -> runBatch();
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
        Double targetSizeMb = null;
        if (convTargetSizeEnable.isSelected()) {
            try {
                double v = Double.parseDouble(convTargetSize.getText() == null ? ""
                        : convTargetSize.getText().trim().replace(',', '.'));
                if (v <= 0) {
                    throw new NumberFormatException();
                }
                targetSizeMb = v;
            } catch (NumberFormatException e) {
                setStatus(t("error.targetSize"), true);
                return;
            }
        }
        Double durationSeconds = null;
        if (targetSizeMb != null) {
            MediaInfo info = probeCache.get(input);
            if ((info == null || info.durationSeconds() <= 0) && binaries.ffprobe() != null) {
                try {
                    info = ProbeService.probe(binaries.ffprobe(), input);
                    probeCache.put(input, info);
                } catch (Exception ignored) {
                    // Durée inconnue.
                }
            }
            if (info == null || info.durationSeconds() <= 0) {
                setStatus(t("error.targetSizeDuration"), true);
                return;
            }
            durationSeconds = info.durationSeconds();
        }
        String container = convContainer.getValue();
        int crf = (int) Math.round(convCrf.getValue());
        int rotate = 0;
        if (convRotate != null && convRotate.getSelectionModel().getSelectedIndex() > 0) {
            rotate = Integer.parseInt(convRotate.getValue());
        }
        CommandBuilder.FilterSpec filters = new CommandBuilder.FilterSpec(rotate,
                convCrop == null ? "" : convCrop.getText(),
                convSharpen != null && convSharpen.isSelected(),
                convDenoise != null && convDenoise.isSelected(),
                convStabilize != null && convStabilize.isSelected());
        Double target = targetSizeMb;
        Double dur = durationSeconds;
        boolean useHw = convHardware != null && convHardware.isSelected() && hardware != null;
        String hwCodec = useHw ? hardware.codec() : null;
        String resolution = requestedResolution();
        if (resolution == null) {
            return;
        }
        List<Integer> removedAudio = removedTrackIndexes(convAudioTrackButtons);
        List<Integer> removedSubs = removedTrackIndexes(convSubTrackButtons);
        if (CommandBuilder.isAudioContainer(container) && convSourceInfo != null
                && !convSourceInfo.audios().isEmpty() && removedAudio.size() >= convSourceInfo.audios().size()) {
            setStatus(t("error.allAudioRemoved"), true);
            return;
        }
        startJob(input, output,
                () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                        input, output, container, convVideoCodec.getValue(), convAudioCodec.getValue(), crf,
                        resolution, convFps.getValue(), convBitrate.getValue(), convSubs.isSelected(),
                        target, dur, hwCodec, filters, removedAudio, removedSubs)),
                useHw ? () -> CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                        input, output, container, convVideoCodec.getValue(), convAudioCodec.getValue(), crf,
                        resolution, convFps.getValue(), convBitrate.getValue(), convSubs.isSelected(),
                        target, dur, null, filters, removedAudio, removedSubs)) : null,
                null);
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
        String end = trimEnd == null ? null : trimEnd.getText();
        if (end != null && !end.isBlank()) {
            double startSec = CommandBuilder.parseTimeSeconds(start);
            double endSec = CommandBuilder.parseTimeSeconds(end);
            if (startSec < 0 || endSec < 0) {
                setStatus(t("error.trimEnd"), true);
                return;
            }
            if (endSec <= startSec) {
                setStatus(t("error.trimEnd"), true);
                return;
            }
            duration = String.format(Locale.ROOT, "%.3f", endSec - startSec);
        }
        if ((start == null || start.isBlank()) && (duration == null || duration.isBlank())) {
            setStatus(t("error.noStartDuration"), true);
            return;
        }
        String finalDuration = duration;
        startJob(input, output, () -> CommandBuilder.trim(new CommandBuilder.TrimSpec(
                input, output, start, finalDuration, trimCopy.isSelected())));
    }

    private void runAudio() {
        int mode = audioMode.getSelectionModel().getSelectedIndex();
        if (mode == AUDIO_ADD) {
            Path video = filePath(audioAddVideo.getText(), t("audio.add.video"));
            if (video == null) {
                return;
            }
            Path source = filePath(audioAddSource.getText(), t("audio.add.source"));
            if (source == null) {
                return;
            }
            Path output = outputPath(audioAddOutput.getText());
            if (output == null) {
                return;
            }
            int idx = audioAddTrack == null ? -1 : audioAddTrack.getSelectionModel().getSelectedIndex();
            if (idx < 0 || idx >= audioAddSourceAudioCount) {
                setStatus(t("error.noAudioStream"), true);
                return;
            }
            int existing = audioCountFor(video);
            String lang = audioAddLanguage.getText() == null ? "" : audioAddLanguage.getText().trim();
            String title = audioAddTitle.getText() == null ? "" : audioAddTitle.getText().trim();
            int trackIndex = idx;
            startJob(video, output, () -> CommandBuilder.addAudioTrack(video, source, trackIndex, lang, title, existing, output));
            return;
        }
        if (mode == AUDIO_CONVERT) {
            Path input = filePath(audioConvInput.getText(), t("common.source"));
            if (input == null) {
                return;
            }
            Path output = outputPath(audioConvOutput.getText());
            if (output == null) {
                return;
            }
            String format = audioConvFormat.getValue();
            startJob(input, output, () -> CommandBuilder.extractAudio(input, output, format));
        } else if (mode == AUDIO_EXTRACT) {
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
            if (subEntries.isEmpty()) {
                setStatus(f("error.needInput", t("subs.file")), true);
                return;
            }
            double offset = 0;
            String offsetText = subOffset == null || subOffset.getText() == null ? "" : subOffset.getText().trim().replace(',', '.');
            if (!offsetText.isEmpty()) {
                try {
                    offset = Double.parseDouble(offsetText);
                    if (Double.isNaN(offset) || Double.isInfinite(offset)) {
                        throw new NumberFormatException();
                    }
                } catch (NumberFormatException e) {
                    setStatus(t("error.subsOffset"), true);
                    return;
                }
            }
            boolean burn = mode == SUBS_BURN;
            List<CommandBuilder.SubtitleInput> inputs = new ArrayList<>();
            int max = burn ? 1 : subEntries.size();
            for (int i = 0; i < max; i++) {
                SubtitleEntry entry = subEntries.get(i);
                if (!Files.isRegularFile(entry.file)) {
                    setStatus(f("error.notFound", entry.file), true);
                    return;
                }
                String fileName = entry.file.getFileName() == null ? "" : entry.file.getFileName().toString();
                if (!CommandBuilder.isTextSubtitle(fileName)) {
                    setStatus(t("error.subsType"), true);
                    return;
                }
                Path prepared;
                try {
                    prepared = SubtitleText.ensureUtf8(entry.file, entry.language);
                } catch (IOException e) {
                    prepared = entry.file;
                }
                if (offset != 0) {
                    try {
                        Path shifted = SubtitleTiming.shiftedFile(prepared, offset);
                        if (shifted == null) {
                            setStatus(t("error.subsOffsetFormat"), true);
                            return;
                        }
                        prepared = shifted;
                    } catch (IOException e) {
                        setStatus(f("status.error", e.getMessage()), true);
                        return;
                    }
                }
                inputs.add(new CommandBuilder.SubtitleInput(prepared, entry.language, entry.title));
            }
            boolean mp4 = output.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp4");
            int existing = subExistingCount;
            List<CommandBuilder.SubtitleInput> commandInputs = List.copyOf(inputs);
            startJob(video, output, () -> CommandBuilder.addSubtitles(video, commandInputs, output, existing, burn, mp4));
        } else if (mode == SUBS_EXTRACT) {
            if (subExtractAll != null && subExtractAll.isSelected()) {
                if (subExistingCount <= 0) {
                    setStatus(t("error.noSubStream"), true);
                    return;
                }
                String fname = output.getFileName().toString();
                int dot = fname.lastIndexOf('.');
                String stem = dot > 0 ? fname.substring(0, dot) : fname;
                for (int i = 0; i < subExistingCount; i++) {
                    Path outI = output.resolveSibling(stem + "." + (i + 1) + ".srt");
                    int idxI = i;
                    startJob(video, outI, () -> CommandBuilder.extractSubtitles(video, idxI, outI));
                }
                return;
            }
            int index = subStream.getSelectionModel().getSelectedIndex();
            if (index < 0) {
                setStatus(t("error.noSubStream"), true);
                return;
            }
            startJob(video, output, () -> CommandBuilder.extractSubtitles(video, index, output));
        } else {
            int removeIdx = subRemoveTrack == null ? 0 : subRemoveTrack.getSelectionModel().getSelectedIndex();
            if (removeIdx > 0) {
                int streamIdx = removeIdx - 1;
                startJob(video, output, () -> CommandBuilder.removeSubtitleTrack(video, streamIdx, output));
            } else {
                startJob(video, output, () -> CommandBuilder.removeSubtitles(video, output));
            }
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
        startJob(input, output, commandSupplier, null, null);
    }

    /** Tache en attente dans la file : lancee des que la tache en cours est terminee. */
    private record QueuedJob(Path input, Path output, List<String> args,
                             Supplier<List<String>> fallbackSupplier,
                             Consumer<FfmpegTask.Result> afterFinish) {
    }

    private void startJob(Path input, Path output, Supplier<List<String>> commandSupplier,
                          Supplier<List<String>> fallbackSupplier, Consumer<FfmpegTask.Result> afterFinish) {
        if (samePath(input, output)) {
            setStatus(t("error.sameFile"), true);
            if (afterFinish != null) {
                afterFinish.accept(new FfmpegTask.Result(-1, false, t("error.sameFile")));
            }
            return;
        }
        String diskProblem = checkDiskSpace(input, output);
        if (diskProblem != null) {
            setStatus(diskProblem, true);
            if (afterFinish != null) {
                afterFinish.accept(new FfmpegTask.Result(-1, false, diskProblem));
            }
            return;
        }
        List<String> args;
        try {
            args = commandSupplier.get();
        } catch (IllegalArgumentException e) {
            setStatus(e.getMessage(), true);
            if (afterFinish != null) {
                afterFinish.accept(new FfmpegTask.Result(-1, false, e.getMessage()));
            }
            return;
        }
        if (running) {
            pendingJobs.addLast(new QueuedJob(input, output, args, fallbackSupplier, afterFinish));
            updateQueueUi();
            appendLog(f("queue.added", output.getFileName()));
            return;
        }
        startJobNow(new QueuedJob(input, output, args, fallbackSupplier, afterFinish));
    }

    private void startNextQueuedJob() {
        if (running || batchRunning || pendingJobs.isEmpty()) {
            updateQueueUi();
            return;
        }
        startJobNow(pendingJobs.removeFirst());
    }

    private void updateQueueUi() {
        updateQueueLabel();
        boolean batchBlocked = running && currentPage == Page.BATCH;
        runButton.setDisable(batchRunning || batchBlocked);
        boolean adding = running && !batchRunning && currentPage != Page.BATCH;
        runButton.setText(adding ? t("bottom.queue") : t("bottom.run"));
        runButton.setGraphic(Icons.icon(adding ? Icons.PLUS : Icons.PLAY, 15));
    }

    private int batchWaitingCount() {
        if (!batchRunning || activeBatchItem == null || batchIndex < 0) {
            return 0;
        }
        return Math.max(0, batchItems.size() - batchIndex - 1);
    }

    private void updateQueueLabel() {
        int waiting = pendingJobs.size() + batchWaitingCount();
        if (waiting <= 0) {
            queueLabel.setText("");
            show(queueLabel, false);
            return;
        }
        if (lastEtaSeconds > 0) {
            queueLabel.setText(f("queue.countEta", waiting, formatDuration(lastEtaSeconds * (1 + waiting))));
        } else {
            queueLabel.setText(f("queue.count", waiting));
        }
        show(queueLabel, true);
    }

    private void startJobNow(QueuedJob job) {
        Path input = job.input();
        Path output = job.output();
        List<String> args = job.args();
        Supplier<List<String>> fallbackSupplier = job.fallbackSupplier();
        Consumer<FfmpegTask.Result> afterFinish = job.afterFinish();

        running = true;
        cancelRequested = false;
        paused = false;
        currentTask = null;
        lastOutput = output;
        if (runeRing != null) {
            runeRing.setActive(true);
        }
        updateQueueUi();
        pauseButton.setDisable(false);
        pauseButton.setText(t("bottom.pause"));
        cancelButton.setDisable(false);
        openOutputButton.setVisible(false);
        openOutputButton.setManaged(false);
        progressBar.setProgress(0);
        progressPercent.setText("0%");
        progressText.getStyleClass().removeAll("status-ok", "status-err");
        progressText.setText(t("status.starting"));
        lastEtaSeconds = -1;
        logArea.clear();
        SoundPlayer.play(SoundPlayer.Cue.START);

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
                List<String> runArgs = verboseArgs(args);
                List<String> full = FfmpegTask.withGlobalArgs(bin.ffmpeg(), runArgs);
                Platform.runLater(() -> {
                    if (verboseMode && logPane != null) {
                        logPane.setExpanded(true);
                    }
                    appendLog("$ " + FfmpegTask.render(full));
                });

                FfmpegTask task = new FfmpegTask(bin.ffmpeg(), runArgs, duration, new ProgressListenerUi());
                currentTask = task;
                if (cancelRequested) {
                    task.cancel();
                }
                FfmpegTask.Result result = task.run();
                if (!result.success() && !result.cancelled() && fallbackSupplier != null) {
                    try {
                        List<String> fallback = verboseArgs(fallbackSupplier.get());
                        Platform.runLater(() -> appendLog(t("status.hardwareFallback")));
                        Platform.runLater(() -> appendLog("$ " + FfmpegTask.render(FfmpegTask.withGlobalArgs(bin.ffmpeg(), fallback))));
                        task = new FfmpegTask(bin.ffmpeg(), fallback, duration, new ProgressListenerUi());
                        currentTask = task;
                        if (cancelRequested) {
                            task.cancel();
                        }
                        result = task.run();
                    } catch (IllegalArgumentException ignored) {
                        // On garde le résultat d'échec initial.
                    }
                }
                FfmpegTask.Result finalResult = result;
                Platform.runLater(() -> {
                    finishJob(finalResult, output);
                    if (afterFinish != null) {
                        afterFinish.accept(finalResult);
                    }
                    startNextQueuedJob();
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    finishJob(new FfmpegTask.Result(-1, false, String.valueOf(e.getMessage())), output);
                    appendLog(f("status.error", e.getMessage()));
                    if (afterFinish != null) {
                        afterFinish.accept(new FfmpegTask.Result(-1, false, String.valueOf(e.getMessage())));
                    }
                    startNextQueuedJob();
                });
            }
        }, "ffmpeg-job");
        worker.setDaemon(true);
        worker.start();
    }

    private final class ProgressListenerUi implements fr.turboffmpeg.engine.ProgressListener {
        private final long startNanos = System.nanoTime();

        @Override
        public void onProgress(double fraction, long outMicros) {
            String time = formatDuration(outMicros / 1_000_000.0);
            BatchItem batchItem = activeBatchItem;
            long pct = fraction >= 0 ? Math.round(fraction * 100) : -1;
            double etaSeconds = -1;
            if (fraction > 0.005 && fraction < 1.0) {
                double elapsed = (System.nanoTime() - startNanos) / 1_000_000_000.0;
                if (elapsed >= 0.5) {
                    etaSeconds = elapsed * (1.0 - fraction) / fraction;
                }
            }
            double eta = etaSeconds;
            Platform.runLater(() -> {
                if (batchItem != null) {
                    batchItem.percent = (int) Math.max(0, pct);
                    batchItem.status = pct >= 0 ? f("batch.status.running", (int) pct) : t("status.starting");
                    if (batchList != null) {
                        batchList.refresh();
                    }
                }
                lastEtaSeconds = eta;
                if (fraction >= 0) {
                    progressBar.setProgress(fraction);
                    progressPercent.setText(pct + "%");
                    if (eta >= 1) {
                        progressText.setText(f("status.runningEta", pct, time, formatDuration(eta)));
                    } else {
                        progressText.setText(f("status.running", pct, time));
                    }
                } else {
                    progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
                    progressPercent.setText("");
                    progressText.setText(f("status.runningUnknown", time));
                }
                updateQueueLabel();
            });
        }

        @Override
        public void onLog(String line) {
            Platform.runLater(() -> appendLog(line));
        }
    }

    private void finishJob(FfmpegTask.Result result, Path output) {
        running = false;
        if (runeRing != null) {
            runeRing.setActive(false);
        }
        lastEtaSeconds = -1;
        currentTask = null;
        paused = false;
        updateQueueUi();
        pauseButton.setDisable(true);
        pauseButton.setText(t("bottom.pause"));
        cancelButton.setDisable(true);
        lastOutput = output;
        progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
        progressText.getStyleClass().removeAll("status-ok", "status-err");
        openOutputButton.setVisible(false);
        openOutputButton.setManaged(false);
        if (result.cancelled()) {
            progressBar.setProgress(0);
            progressPercent.setText("0%");
            progressText.setText(t("status.cancelled"));
            appendLog(t("status.taskCancelled"));
            SoundPlayer.play(SoundPlayer.Cue.CANCEL);
        } else if (result.success()) {
            progressBar.setProgress(1);
            progressPercent.setText("100%");
            progressText.setText(f("status.done", output.getFileName()));
            progressText.getStyleClass().add("status-ok");
            openOutputButton.setVisible(true);
            openOutputButton.setManaged(true);
            appendLog(f("status.done", output));
            SoundPlayer.play(SoundPlayer.Cue.DONE);
        } else {
            progressBar.setProgress(0);
            progressPercent.setText("0%");
            progressText.setText(f("status.failed", result.exitCode()));
            progressText.getStyleClass().add("status-err");
            appendLog(f("status.failed", result.exitCode()));
            SoundPlayer.play(SoundPlayer.Cue.ERROR);
            if (result.errorSummary() != null && !result.errorSummary().isBlank()) {
                appendLog(result.errorSummary());
            }
            String hint = explainFfmpegError(result.errorSummary());
            String shown = hint != null ? hint : t("error.ffmpeg.generic");
            progressText.setText(shown);
            appendLog(shown);
        }
    }

    /** Meme fichier (chemin identique, lien, casse ou chemin relatif). */
    private static boolean samePath(Path a, Path b) {
        if (a == null || b == null) {
            return false;
        }
        Path na = a.toAbsolutePath().normalize();
        Path nb = b.toAbsolutePath().normalize();
        if (na.equals(nb)) {
            return true;
        }
        try {
            return Files.exists(nb) && Files.isSameFile(na, nb);
        } catch (IOException e) {
            return false;
        }
    }

    /** Verifie l'espace libre avant de lancer une tache. Renvoie un message d'erreur ou null. */
    private String checkDiskSpace(Path input, Path output) {
        try {
            if (input == null || output == null || !Files.isRegularFile(input)) {
                return null;
            }
            Path dir = output.toAbsolutePath().getParent();
            while (dir != null && !Files.exists(dir)) {
                dir = dir.getParent();
            }
            if (dir == null) {
                return null;
            }
            long need = Files.size(input);
            if (need <= 0) {
                return null;
            }
            java.nio.file.FileStore store = Files.getFileStore(dir);
            long free = store.getUsableSpace();
            if (free > 0 && free < need) {
                return f("error.diskSpace", formatBytes(free), formatBytes(need));
            }
        } catch (Exception ignored) {
            // Verification impossible : on laisse ffmpeg decider.
        }
        return null;
    }

    /** Traduit les erreurs ffmpeg courantes en conseil lisible. */
    private String explainFfmpegError(String raw) {
        String s = raw == null ? "" : raw.toLowerCase(Locale.ROOT);
        if (s.isBlank()) {
            return null;
        }
        if (s.contains("no space left on device")) {
            return t("error.ffmpeg.space");
        }
        if (s.contains("permission denied") || s.contains("operation not permitted")) {
            return t("error.ffmpeg.permission");
        }
        if (s.contains("unknown encoder") || s.contains("encoder not found") || s.contains("unknown filter")
                || s.contains("not currently supported in container") || s.contains("could not find tag for codec")) {
            return t("error.ffmpeg.codec");
        }
        if (s.contains("invalid data found") || s.contains("moov atom not found") || s.contains("no such file")
                || s.contains("could not find codec parameters") || s.contains("does not contain any stream")
                || s.contains("error opening input") || s.contains("output file is empty")
                || s.contains("no audio streams found") || s.contains("matches no streams")) {
            return t("error.ffmpeg.input");
        }
        return null;
    }

    /** En mode verbeux, ffmpeg affiche tous ses details dans le journal. */
    private List<String> verboseArgs(List<String> args) {
        if (!verboseMode) {
            return args;
        }
        List<String> out = new ArrayList<>(args.size() + 2);
        out.add("-loglevel");
        out.add("verbose");
        out.addAll(args);
        return out;
    }

    private void appendLog(String line) {
        logArea.appendText(line + "\n");
        if (verboseMode) {
            System.out.println("[TurboFFMPEG] " + line);
        }
    }

    private void setStatus(String message, boolean error) {
        setStatus(message, error, error);
    }

    private void setStatus(String message, boolean error, boolean sound) {
        progressText.setText(message);
        progressBar.setProgress(0);
        progressPercent.setText("");
        openOutputButton.setVisible(false);
        openOutputButton.setManaged(false);
        progressText.getStyleClass().removeAll("status-ok", "status-err");
        progressText.getStyleClass().add(error ? "status-err" : "status-ok");
        appendLog(message);
        if (sound) {
            SoundPlayer.play(SoundPlayer.Cue.ERROR);
        }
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
        Label previewTitle = label(t("theme.dialog.preview"));
        VBox previewCard = new VBox(8);
        previewCard.getStyleClass().add("theme-preview-card");
        Label pvBrand = new Label("TurboFFMPEG");
        pvBrand.getStyleClass().add("brand");
        Label pvText = new Label(t("theme.dialog.header"));
        pvText.getStyleClass().add("hint");
        pvText.setWrapText(true);
        Button pvPrimary = new Button(t("bottom.run"));
        pvPrimary.getStyleClass().add("primary");
        pvPrimary.setMouseTransparent(true);
        Button pvGhost = new Button(t("about.title"));
        pvGhost.getStyleClass().add("ghost");
        pvGhost.setMouseTransparent(true);
        previewCard.getChildren().addAll(pvBrand, pvText, new HBox(8, pvPrimary, pvGhost));
        VBox preview = new VBox(8, previewTitle, previewCard);
        preview.getStyleClass().add("theme-preview");

        Runnable updatePreview = () -> preview.setStyle(themeFromPickers(name.getText(), bg, surface, text, accent).rootStyle());
        bg.valueProperty().addListener((o, a, b) -> updatePreview.run());
        surface.valueProperty().addListener((o, a, b) -> updatePreview.run());
        text.valueProperty().addListener((o, a, b) -> updatePreview.run());
        accent.valueProperty().addListener((o, a, b) -> updatePreview.run());
        updatePreview.run();

        VBox content = new VBox(4, g, preview);
        dialog.getDialogPane().setContent(content);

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
            return themeFromPickers(name.getText(), bg, surface, text, accent);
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
        Dialog<ButtonType> dialog = new Dialog<>();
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

        CheckBox soundBox = new CheckBox(t("settings.sounds"));
        soundBox.setSelected(SoundPlayer.isEnabled());

        CheckBox autoUpdateBox = new CheckBox(t("settings.autoUpdate"));
        autoUpdateBox.setSelected(autoUpdate);

        CheckBox verboseBox = new CheckBox(t("settings.verbose"));
        verboseBox.setSelected(verboseMode);

        CheckBox sameFolderBox = new CheckBox(t("settings.sameFolder"));
        sameFolderBox.setSelected(sameOutputFolder);
        TextField outDirField = new TextField(config.get("output.dir", ""));
        outDirField.setPromptText(t("settings.outputDir"));
        outDirField.setPrefWidth(360);
        Button chooseOutDir = new Button(t("batch.chooseFolder"));
        chooseOutDir.getStyleClass().add("ghost");
        Runnable syncOutDir = () -> {
            boolean same = sameFolderBox.isSelected();
            outDirField.setDisable(same);
            chooseOutDir.setDisable(same);
        };
        sameFolderBox.selectedProperty().addListener((o, a, b) -> syncOutDir.run());
        syncOutDir.run();
        chooseOutDir.setOnAction(e -> {
            DirectoryChooser chooser = new DirectoryChooser();
            chooser.setTitle(t("settings.outputDir"));
            String current = outDirField.getText() == null ? "" : outDirField.getText().trim();
            if (!current.isEmpty()) {
                try {
                    Path p = Path.of(current);
                    if (Files.isDirectory(p)) {
                        chooser.setInitialDirectory(p.toFile());
                    }
                } catch (RuntimeException ignored) {
                    // Dossier invalide : on garde le dossier par defaut.
                }
            }
            File dir = chooser.showDialog(getScene() == null ? null : getScene().getWindow());
            if (dir != null) {
                outDirField.setText(dir.getAbsolutePath());
            }
        });
        HBox outDirRow = new HBox(8, outDirField, chooseOutDir);
        HBox.setHgrow(outDirField, Priority.ALWAYS);
        TextField openSubtitlesKeyField = new TextField(config.openSubtitlesKey());
        openSubtitlesKeyField.setPromptText(t("settings.opensubtitles"));
        openSubtitlesKeyField.setPrefWidth(360);

        String modeText = config.isPortable() ? t("mode.portable") : t("mode.installed");
        VBox box = new VBox(10,
                label(t("ffmpeg.label") + " - " + t("settings.ffmpeg.path")),
                pathField,
                label(t("settings.ffmpeg.hint")),
                label(t("settings.language")),
                langBox,
                label(t("settings.languageNote")),
                soundBox,
                autoUpdateBox,
                verboseBox,
                sameFolderBox,
                outDirRow,
                label(t("settings.opensubtitles")),
                openSubtitlesKeyField,
                label(t("settings.opensubtitles.hint")),
                label(f("settings.mode", modeText)));
        box.setPadding(new Insets(14));
        dialog.getDialogPane().setContent(box);

        java.util.Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            String path = pathField.getText() == null ? "" : pathField.getText().trim();
            config.set("ffmpeg.path", path);
            String language = langBox.getValue();
            if (language != null) {
                config.set("language", language);
            }
            SoundPlayer.setEnabled(soundBox.isSelected());
            config.set("sound.enabled", String.valueOf(soundBox.isSelected()));
            autoUpdate = autoUpdateBox.isSelected();
            config.set("update.auto", String.valueOf(autoUpdate));
            verboseMode = verboseBox.isSelected();
            config.set("log.verbose", String.valueOf(verboseMode));
            if (verboseMode && logPane != null) {
                logPane.setExpanded(true);
            }
            sameOutputFolder = sameFolderBox.isSelected();
            config.set("output.sameFolder", String.valueOf(sameOutputFolder));
            String outDirText = outDirField.getText() == null ? "" : outDirField.getText().trim();
            defaultOutputDir = null;
            if (!outDirText.isEmpty()) {
                try {
                    Path parsed = Path.of(outDirText).toAbsolutePath().normalize();
                    if (Files.isDirectory(parsed)) {
                        defaultOutputDir = parsed;
                    }
                } catch (RuntimeException ignored) {
                    defaultOutputDir = null;
                }
            }
            config.set("output.dir", defaultOutputDir == null ? "" : defaultOutputDir.toString());
            config.setOpenSubtitlesKey(openSubtitlesKeyField.getText());
            boolean saved = config.save();
            if (onlineInfo != null) {
                onlineInfo.setMessage(onlineInfoText(), "info");
            }
            if (!saved) {
                setStatus(t("settings.saveError"), true);
            }
            binaries = FfmpegLocator.locate(path);
            refreshSidebarFfmpeg();
            updateConvSuggestion();
            updateTrimSuggestion();
            updateExtractSuggestion();
            updateNormSuggestion();
            updateReplaceSuggestion();
            updateSubSuggestion();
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
        ImageView logo = new ImageView(AppIcon.image());
        logo.setFitWidth(52);
        logo.setFitHeight(52);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);
        VBox brandBox = new VBox(2, brandLabel, versionLabel);
        brandBox.setAlignment(Pos.CENTER_LEFT);
        HBox brandRow = new HBox(12, logo, brandBox);
        brandRow.setAlignment(Pos.CENTER_LEFT);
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

        Button checkUpdates = new Button(t("update.check"));
        checkUpdates.getStyleClass().add("ghost");
        checkUpdates.setOnAction(e -> {
            // Ferme À propos pour que le résultat (ou la mise à jour) soit visible dans la fenêtre principale.
            dialog.close();
            Platform.runLater(() -> checkForUpdates(true));
        });

        VBox box = new VBox(6, brandRow, new Separator(),
                authorLabel, emailLabel, aiLabel, copyrightLabel, new Separator(),
                warningLabel, licenseLink, ffmpegLabel, sourceLink, checkUpdates);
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
        updateResponsiveLayout();
        if (binaries == null) {
            setStatus(t("status.notFound"), true);
        } else {
            setStatus(f("status.detected", binaries.ffmpeg()), false);
        }
    }

    // ------------------------------------------------------------------
    // Analyse et aide
    // ------------------------------------------------------------------

    private static final class MessageBar extends FlowPane {
        MessageBar() {
            super(8, 8);
            setMaxWidth(Double.MAX_VALUE);
            setAlignment(Pos.CENTER_LEFT);
        }

        void setMessage(String text, String kind) {
            Label l = new Label(text);
            l.setWrapText(true);
            l.setMaxWidth(660);
            String iconPath = "error".equals(kind) ? Icons.WARNING
                    : "ok".equals(kind) ? Icons.CHECK : Icons.INFO;
            l.setGraphic(Icons.icon(iconPath, 14));
            l.getStyleClass().addAll("info-chip", "msg-" + kind);
            getChildren().setAll(l);
        }

        void setError(String text) {
            setMessage(text, "error");
        }

        void setMediaInfo(MediaInfo info, String extra) {
            getChildren().clear();
            for (String part : describe(info).split(" \\| ")) {
                if (!part.isBlank()) {
                    addChip(part);
                }
            }
            if (extra != null && !extra.isBlank()) {
                addChip(extra);
            }
        }

        private void addChip(String text) {
            Label l = new Label(text);
            l.getStyleClass().add("info-chip");
            getChildren().add(l);
        }
    }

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

    private void trackOutput(TextField field) {
        activeOutput = field;
        if (field != null) {
            field.textProperty().addListener((o, a, b) -> refreshPlannedOutput());
        }
        refreshPlannedOutput();
    }

    private void refreshPlannedOutput() {
        if (plannedOutput == null || plannedOutputRow == null) {
            return;
        }
        String text = activeOutput == null || activeOutput.getText() == null ? "" : activeOutput.getText().trim();
        plannedOutput.setText(text);
        plannedOutput.setTooltip(text.isBlank() ? null : new Tooltip(text));
        show(plannedOutputRow, !text.isBlank());
    }

    private void handleDroppedFiles(List<File> files) {
        if (files == null || files.isEmpty()) {
            return;
        }
        List<Path> paths = new ArrayList<>();
        for (File f : files) {
            if (f != null && f.isFile()) {
                paths.add(f.toPath().toAbsolutePath().normalize());
            }
        }
        if (paths.isEmpty()) {
            return;
        }
        switch (currentPage) {
            case CONVERT -> setConvertInput(paths.get(0));
            case TRIM -> setTrimInput(paths.get(0));
            case AUDIO -> {
                int mode = audioMode == null ? AUDIO_CONVERT : audioMode.getSelectionModel().getSelectedIndex();
                if (mode == AUDIO_CONVERT) {
                    setAudioConvInput(paths.get(0));
                } else if (mode == AUDIO_EXTRACT) {
                    setExtractInput(paths.get(0));
                } else if (mode == AUDIO_NORMALIZE) {
                    setNormInput(paths.get(0));
                } else {
                    setReplaceVideoInput(paths.get(0));
                    if (paths.size() > 1 && replaceAudio != null) {
                        replaceAudio.setText(paths.get(1).toString());
                    }
                }
            }
            case SUBS -> {
                Path video = null;
                List<Path> subFiles = new ArrayList<>();
                for (Path p : paths) {
                    String name = p.getFileName() == null ? "" : p.getFileName().toString();
                    if (CommandBuilder.isTextSubtitle(name)) {
                        subFiles.add(p);
                    } else if (video == null) {
                        video = p;
                    }
                }
                if (video != null) {
                    setSubVideoInput(video);
                }
                for (Path s : subFiles) {
                    String name = s.getFileName() == null ? "" : s.getFileName().toString();
                    addSubtitleEntry(s, guessSubLanguage(name), "");
                }
                List<File> archives = new ArrayList<>();
                for (Path p : paths) {
                    String name = p.getFileName() == null ? "" : p.getFileName().toString();
                    if (SubtitleArchive.isArchive(name)) {
                        archives.add(p.toFile());
                    }
                }
                if (!archives.isEmpty()) {
                    addSubtitleFiles(archives);
                }
            }
            case BATCH -> addBatchFiles(files);
        }
    }

    private void startHardwareDetection() {
        if (binaries == null || binaries.ffmpeg() == null) {
            return;
        }
        FfmpegLocator.Binaries bin = binaries;
        Thread t = new Thread(() -> {
            HardwareEncoder.Encoder enc = HardwareEncoder.detect(bin.ffmpeg());
            Platform.runLater(() -> {
                hardware = enc;
                applyHardwareToCheckBox(convHardware);
                applyHardwareToCheckBox(batchHardware);
            });
        }, "hardware-detect");
        t.setDaemon(true);
        t.start();
    }

    private void applyHardwareToCheckBox(CheckBox cb) {
        if (cb == null) {
            return;
        }
        String text = hardware == null
                ? t("convert.hardware") + " — " + t("convert.hardware.none")
                : t("convert.hardware") + " — " + f("convert.hardware.tip", hardware.label());
        cb.setText(text);
        cb.setTooltip(new Tooltip(text));
        cb.setDisable(hardware == null);
        cb.setSelected(hardware != null);
    }

    private void checkForUpdates(boolean userInitiated) {
        if (userInitiated) {
            setStatus(t("update.checking"), false, false);
        }
        Thread t = new Thread(() -> {
            UpdateChecker.Release release = null;
            boolean failed = false;
            try {
                release = UpdateChecker.latest();
            } catch (Exception e) {
                failed = true;
            }
            final UpdateChecker.Release found = release;
            final boolean error = failed;
            Platform.runLater(() -> {
                if (found != null && UpdateChecker.isNewer(Version.CURRENT, found.tag())) {
                    if (autoUpdate) {
                        startSilentUpdate(found);
                    } else {
                        showUpdateDialog(found);
                    }
                } else if (userInitiated) {
                    if (error || found == null) {
                        setStatus(t("update.error"), true);
                    } else {
                        setStatus(f("update.none", Version.CURRENT), false);
                    }
                }
            });
        }, "update-check");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Mise a jour silencieuse : telechargement en arriere-plan, verification SHA256,
     * puis installation immediate (AppImage) ou au prochain demarrage (.sh / portable).
     * Aucun dialogue n'est affiche ; un simple message apparait dans la barre d'etat.
     */
    private void startSilentUpdate(UpdateChecker.Release release) {
        Thread t = new Thread(() -> {
            try {
                String version = fr.turboffmpeg.engine.AutoUpdater.normalizeVersion(release.tag());
                fr.turboffmpeg.engine.AutoUpdater.Plan plan =
                        fr.turboffmpeg.engine.AutoUpdater.planFor(version, config);
                if (plan == null) {
                    Platform.runLater(() -> showUpdateDialog(release));
                    return;
                }
                fr.turboffmpeg.engine.AutoUpdater.PrepareResult result =
                        fr.turboffmpeg.engine.AutoUpdater.prepare(plan, version, config, (done, total) -> {
                            if (running) {
                                return;
                            }
                            double fraction = total > 0 ? Math.min(1.0, (double) done / total) : -1;
                            String pctText = total > 0 ? Math.min(100, Math.round(done * 100.0 / total)) + " %" : "…";
                            Platform.runLater(() -> {
                                if (running) {
                                    return;
                                }
                                progressBar.setProgress(fraction >= 0 ? fraction : ProgressBar.INDETERMINATE_PROGRESS);
                                progressPercent.setText(total > 0 ? pctText : "");
                                progressText.getStyleClass().removeAll("status-ok", "status-err");
                                progressText.setText(f("update.downloading", version, pctText));
                            });
                        });
                String message = f(result == fr.turboffmpeg.engine.AutoUpdater.PrepareResult.INSTALLED_NOW
                        ? "update.readyRestart" : "update.readyNextStart", version);
                Platform.runLater(() -> {
                    if (running) {
                        appendLog(message);
                        return;
                    }
                    setStatus(message, false, false);
                    progressBar.setProgress(1);
                    progressPercent.setText("100%");
                    PauseTransition delay = new PauseTransition(Duration.seconds(1.5));
                    delay.setOnFinished(ev -> relaunchForUpdate());
                    delay.play();
                });
            } catch (Exception e) {
                Platform.runLater(() -> showUpdateDialog(release));
            }
        }, "update-silent");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Relance l'application apres une mise a jour pour l'activer : AppImage remplacee,
     * ou .sh / portable ou la mise a jour s'applique au demarrage.
     */
    private void relaunchForUpdate() {
        if (running) {
            return;
        }
        List<String> cmd = null;
        String appImage = System.getenv("APPIMAGE");
        try {
            if (appImage != null && !appImage.isBlank() && Files.isExecutable(Path.of(appImage))) {
                cmd = List.of(appImage);
            }
        } catch (RuntimeException ignored) {
            cmd = null;
        }
        if (cmd == null && config != null && config.appDir() != null) {
            Path root = config.appDir();
            List<Path> candidates = List.of(
                    root.resolve("bin/TurboFFMPEG"),
                    root.resolve("../bin/TurboFFMPEG").normalize(),
                    root.resolve("bin/turboffmpeg"),
                    root.resolve("../bin/turboffmpeg").normalize());
            for (Path c : candidates) {
                try {
                    if (Files.isExecutable(c)) {
                        cmd = List.of(c.toString());
                        break;
                    }
                } catch (RuntimeException ignored) {
                    // Candidat ignore.
                }
            }
        }
        if (cmd == null) {
            return;
        }
        try {
            new ProcessBuilder(cmd).start();
            Platform.exit();
        } catch (IOException ignored) {
            // Pas de relance possible : le message affiche reste valable.
        }
    }

    private void showUpdateDialog(UpdateChecker.Release release) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(t("update.title"));
        alert.setHeaderText(null);
        Label msg = new Label(f("update.available", release.tag(), Version.CURRENT));
        msg.setWrapText(true);
        Hyperlink link = new Hyperlink(release.url());
        link.setOnAction(e -> openUrl(release.url()));
        alert.getDialogPane().setContent(new VBox(8, msg, link));
        alert.getDialogPane().setMinWidth(420);
        alert.showAndWait();
    }

    private void openUrl(String url) {
        try {
            if (openExternal(url)) {
                return;
            }
        } catch (Throwable ignored) {
            // Affichage de l'adresse ci-dessous.
        }
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(t("update.title"));
        alert.setHeaderText(null);
        alert.setContentText(url);
        alert.showAndWait();
    }

    private static String describe(MediaInfo info) {
        StringBuilder sb = new StringBuilder();
        sb.append(f("info.duration", info.durationText()));
        if (info.formatName() != null && !info.formatName().isBlank()) {
            sb.append(" | ").append(f("info.format", info.formatName()));
        }
        if (info.sizeBytes() > 0) {
            String size = info.sizeBytes() < 1048576
                    ? String.format(Locale.ROOT, "%.0f kB", info.sizeBytes() / 1024.0)
                    : String.format(Locale.ROOT, "%.1f MB", info.sizeBytes() / 1048576.0);
            sb.append(" | ").append(f("info.size", size));
        }
        if (info.bitrate() > 0) {
            sb.append(" | ").append(f("info.bitrate", String.format(Locale.ROOT, "%d kb/s", info.bitrate() / 1000)));
        }
        MediaInfo.Stream v = info.firstVideo().orElse(null);
        if (v != null) {
            sb.append(" | ").append(f("info.video", v.codec(), v.width(), v.height()));
            String fps = fpsText(v.frameRate());
            if (!fps.isBlank()) {
                sb.append(" ").append(f("info.fps", fps));
            }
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

    private Theme themeFromPickers(String name, ColorPicker bg, ColorPicker surface, ColorPicker text, ColorPicker accent) {
        String bgHex = toHex(bg.getValue());
        String surfaceHex = toHex(surface.getValue());
        String textHex = toHex(text.getValue());
        String accentHex = toHex(accent.getValue());
        boolean darkBg = luminance(bg.getValue()) < 0.45;
        String surfaceAlt = toHex(mix(surface.getValue(), darkBg ? Color.WHITE : Color.BLACK, 0.08));
        String border = toHex(mix(surface.getValue(), text.getValue(), 0.18));
        String muted = toHex(mix(text.getValue(), bg.getValue(), 0.45));
        String accentText = luminance(accent.getValue()) > 0.6 ? "#111827" : "#FFFFFF";
        String themeName = name == null || name.isBlank() ? t("theme.defaultName") : name.trim();
        return new Theme("", themeName, false, bgHex, surfaceHex, surfaceAlt, border,
                textHex, muted, accentHex, accentText, "#DC2626", "#16A34A");
    }

    private HBox fileRow(TextField field, String buttonText, boolean saveDialog, Consumer<File> onChosen) {
        Button browse = new Button(buttonText);
        browse.getStyleClass().add("ghost");
        browse.setGraphic(Icons.icon(saveDialog ? Icons.SAVE : Icons.FILE, 15));
        browse.setAlignment(Pos.CENTER_LEFT);
        browse.setContentDisplay(ContentDisplay.LEFT);
        browse.setGraphicTextGap(8);
        lastBrowseButton = browse;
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
                                "*.mp4", "*.mkv", "*.mov", "*.avi", "*.webm", "*.flv", "*.ts", "*.m4v", "*.3gp",
                                "*.wmv", "*.mpg", "*.mp3", "*.wav", "*.flac", "*.aac", "*.m4a", "*.ogg", "*.opus",
                                "*.wma", "*.aiff", "*.srt", "*.ass", "*.vtt"),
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
        addRow(grid, rowIndex, labelText, control, null);
    }

    private void addRow(GridPane grid, int rowIndex, String labelText, Node control, String tooltipText) {
        Label l = new Label(labelText);
        l.getStyleClass().add("field-label");
        l.setMinWidth(190);
        l.setPrefWidth(190);
        if (tooltipText != null && !tooltipText.isBlank()) {
            Tooltip tip = new Tooltip(tooltipText);
            tip.setWrapText(true);
            tip.setMaxWidth(420);
            l.setTooltip(tip);
        }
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
        VBox box = new VBox(14);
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
    private String suggest(TextField output, String lastSuggestion, String inputText,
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
        if (!sameOutputFolder && defaultOutputDir != null) {
            dir = defaultOutputDir;
        }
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

    private static String fpsText(String rate) {
        if (rate == null || rate.isBlank() || "0/0".equals(rate)) {
            return "";
        }
        int slash = rate.indexOf('/');
        try {
            if (slash > 0) {
                double num = Double.parseDouble(rate.substring(0, slash));
                double den = Double.parseDouble(rate.substring(slash + 1));
                if (den > 0) {
                    double fps = num / den;
                    return Math.abs(fps - Math.rint(fps)) < 0.01
                            ? String.valueOf((long) Math.rint(fps))
                            : String.format(Locale.ROOT, "%.2f", fps);
                }
            }
            return rate;
        } catch (NumberFormatException e) {
            return rate;
        }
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
