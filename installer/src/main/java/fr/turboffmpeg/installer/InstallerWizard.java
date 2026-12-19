package fr.turboffmpeg.installer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ImageIcon;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Assistant d'installation : langue, mode, options, progression, fin.
 */
final class InstallerWizard extends JFrame {

    private static final String CARD_LANG = "lang";
    private static final String CARD_MODE = "mode";
    private static final String CARD_OPTIONS = "options";
    private static final String CARD_PROGRESS = "progress";
    private static final String CARD_DONE = "done";

    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);
    private String currentCard = CARD_LANG;

    // En-tête
    private final JLabel headerTitle = new JLabel();
    private final JLabel headerSub = new JLabel();

    // Langue
    private final JComboBox<String> languageBox = new JComboBox<>();

    // Mode
    private final JRadioButton rbCustom = new JRadioButton();
    private final JRadioButton rbPortable = new JRadioButton();
    private final JLabel customDesc = new JLabel();
    private final JLabel portableDesc = new JLabel();
    private final JTextArea portableNote = new JTextArea();

    // Options
    private final JLabel folderLabel = new JLabel();
    private final JTextField folderField = new JTextField();
    private final JButton browseButton = new JButton();
    private final JCheckBox cbDesktop = new JCheckBox();
    private final JCheckBox cbMenu = new JCheckBox();
    private final JCheckBox cbFfmpeg = new JCheckBox();
    private final JLabel ffmpegInfo = new JLabel();
    private final JLabel javaInfo = new JLabel();
    private final JCheckBox cbLaunch = new JCheckBox();
    private boolean folderEdited;

    // Progression
    private final JLabel progressLabel = new JLabel();
    private final JProgressBar progressBar = new JProgressBar(0, 100);
    private SwingWorker<InstallCore.Result, Object> worker;

    // Fin
    private final JTextArea doneArea = new JTextArea();
    private final JButton openFolderButton = new JButton();
    private Path installedDir;

    // Pied de page
    private final JButton backButton = new JButton();
    private final JButton nextButton = new JButton();
    private final JButton cancelButton = new JButton();

    InstallerWizard() {
        super();
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                onCancel();
            }
        });

        Lang.set("fr");

        for (String code : Lang.LANGUAGES) {
            languageBox.addItem(code);
        }
        languageBox.setSelectedItem(Lang.current());
        languageBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        languageBox.setMaximumSize(new Dimension(340, 32));
        languageBox.setPreferredSize(new Dimension(340, 32));
        languageBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, "", index, isSelected, cellHasFocus);
                if (value instanceof String code) {
                    label.setText(Lang.languageName(code));
                    label.setIcon(Lang.flag(code));
                    label.setIconTextGap(8);
                }
                return label;
            }
        });
        languageBox.addActionListener(e -> {
            if (languageBox.getSelectedItem() instanceof String code) {
                switchLanguage(code);
            }
        });

        JPanel langCard = new JPanel();
        langCard.setLayout(new BoxLayout(langCard, BoxLayout.Y_AXIS));
        langCard.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        langCard.add(languageBox);

        // Mode
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(rbCustom);
        modeGroup.add(rbPortable);
        rbCustom.setSelected(true);
        rbCustom.addActionListener(e -> onModeChanged());
        rbPortable.addActionListener(e -> onModeChanged());

        JPanel modeCard = new JPanel();
        modeCard.setLayout(new BoxLayout(modeCard, BoxLayout.Y_AXIS));
        modeCard.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        rbCustom.setFont(rbCustom.getFont().deriveFont(Font.BOLD, 14f));
        rbPortable.setFont(rbPortable.getFont().deriveFont(Font.BOLD, 14f));
        for (JLabel l : List.of(customDesc, portableDesc)) {
            l.setBorder(BorderFactory.createEmptyBorder(0, 24, 12, 0));
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        rbCustom.setAlignmentX(Component.LEFT_ALIGNMENT);
        rbPortable.setAlignmentX(Component.LEFT_ALIGNMENT);
        portableNote.setEditable(false);
        portableNote.setOpaque(false);
        portableNote.setLineWrap(true);
        portableNote.setWrapStyleWord(true);
        portableNote.setBorder(BorderFactory.createEmptyBorder(4, 24, 0, 0));
        portableNote.setAlignmentX(Component.LEFT_ALIGNMENT);
        portableNote.setForeground(new Color(90, 90, 90));
        modeCard.add(rbCustom);
        modeCard.add(customDesc);
        modeCard.add(Box.createVerticalStrut(6));
        modeCard.add(rbPortable);
        modeCard.add(portableDesc);
        modeCard.add(portableNote);

        // Options
        JPanel optionsCard = new JPanel();
        optionsCard.setLayout(new BoxLayout(optionsCard, BoxLayout.Y_AXIS));
        optionsCard.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        folderLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel folderRow = new JPanel(new BorderLayout(8, 0));
        folderRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        folderRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        folderRow.add(folderField, BorderLayout.CENTER);
        folderRow.add(browseButton, BorderLayout.EAST);
        browseButton.addActionListener(e -> chooseFolder());
        folderField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                folderEdited = true;
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                folderEdited = true;
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                folderEdited = true;
            }
        });
        for (javax.swing.JComponent c : new javax.swing.JComponent[]{folderLabel, folderRow, cbDesktop, cbMenu,
                cbFfmpeg, ffmpegInfo, javaInfo, cbLaunch}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        ffmpegInfo.setForeground(new Color(90, 90, 90));
        javaInfo.setForeground(new Color(90, 90, 90));
        optionsCard.add(folderLabel);
        optionsCard.add(Box.createVerticalStrut(6));
        optionsCard.add(folderRow);
        optionsCard.add(Box.createVerticalStrut(18));
        optionsCard.add(cbDesktop);
        optionsCard.add(Box.createVerticalStrut(8));
        optionsCard.add(cbMenu);
        optionsCard.add(Box.createVerticalStrut(16));
        optionsCard.add(cbFfmpeg);
        optionsCard.add(Box.createVerticalStrut(4));
        optionsCard.add(ffmpegInfo);
        optionsCard.add(Box.createVerticalStrut(14));
        optionsCard.add(javaInfo);
        optionsCard.add(Box.createVerticalStrut(18));
        optionsCard.add(cbLaunch);
        optionsCard.add(Box.createVerticalGlue());
        JScrollPane optionsScroll = new JScrollPane(optionsCard);
        optionsScroll.setBorder(null);

        // Progression
        JPanel progressCard = new JPanel(new BorderLayout(0, 16));
        progressCard.setBorder(BorderFactory.createEmptyBorder(50, 28, 50, 28));
        progressBar.setStringPainted(true);
        progressCard.add(progressLabel, BorderLayout.NORTH);
        progressCard.add(progressBar, BorderLayout.CENTER);

        // Fin
        JPanel doneCard = new JPanel(new BorderLayout(0, 12));
        doneCard.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        doneArea.setEditable(false);
        doneArea.setLineWrap(true);
        doneArea.setWrapStyleWord(true);
        doneArea.setOpaque(false);
        doneArea.setFont(doneArea.getFont().deriveFont(14f));
        doneCard.add(doneArea, BorderLayout.CENTER);
        JPanel doneButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        doneButtons.add(openFolderButton);
        doneCard.add(doneButtons, BorderLayout.SOUTH);
        openFolderButton.addActionListener(e -> openFolder());

        cardPanel.add(langCard, CARD_LANG);
        cardPanel.add(modeCard, CARD_MODE);
        cardPanel.add(optionsScroll, CARD_OPTIONS);
        cardPanel.add(progressCard, CARD_PROGRESS);
        cardPanel.add(doneCard, CARD_DONE);

        // En-tête
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBorder(BorderFactory.createEmptyBorder(18, 28, 14, 28));
        header.setBackground(new Color(20, 120, 110));
        ImageIcon logo = Lang.appLogo(44);
        if (logo != null) {
            header.add(new JLabel(logo), BorderLayout.WEST);
        }
        JPanel headerText = new JPanel();
        headerText.setOpaque(false);
        headerText.setLayout(new BoxLayout(headerText, BoxLayout.Y_AXIS));
        headerTitle.setFont(headerTitle.getFont().deriveFont(Font.BOLD, 18f));
        headerTitle.setForeground(Color.WHITE);
        headerSub.setForeground(new Color(225, 245, 242));
        headerText.add(headerTitle);
        headerText.add(Box.createVerticalStrut(4));
        headerText.add(headerSub);
        header.add(headerText, BorderLayout.CENTER);

        // Pied
        JPanel footer = new JPanel(new BorderLayout());
        JLabel credit = new JLabel("TurboFFMPEG " + InstallCore.VERSION
                + " - David HARPUTOGLU - kasparof57@gmail.com");
        credit.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 12));
        credit.setFont(credit.getFont().deriveFont(10f));
        credit.setForeground(new Color(100, 100, 100));
        JPanel footerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        footerButtons.add(backButton);
        footerButtons.add(nextButton);
        footerButtons.add(cancelButton);
        footer.add(credit, BorderLayout.WEST);
        footer.add(footerButtons, BorderLayout.EAST);
        backButton.addActionListener(e -> goBack());
        nextButton.addActionListener(e -> goNext());
        cancelButton.addActionListener(e -> onCancel());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(header, BorderLayout.NORTH);
        getContentPane().add(cardPanel, BorderLayout.CENTER);
        getContentPane().add(footer, BorderLayout.SOUTH);

        setSize(640, 470);
        setMinimumSize(new Dimension(600, 440));
        setLocationRelativeTo(null);
        setIconImages(loadIconImages());
        updateTexts();
        showCard(CARD_LANG);
    }

    private static List<Image> loadIconImages() {
        List<Image> images = new ArrayList<>();
        URL url = InstallerWizard.class.getResource("/payload/turboffmpeg.png");
        if (url != null) {
            Image base = new ImageIcon(url).getImage();
            for (int size : new int[]{16, 24, 32, 48, 64, 128, 256}) {
                images.add(base.getScaledInstance(size, size, Image.SCALE_SMOOTH));
            }
        }
        return images;
    }

    // ------------------------------------------------------------------
    // Textes
    // ------------------------------------------------------------------

    private void switchLanguage(String code) {
        Lang.set(code);
        boolean rtl = Lang.isRtl(Lang.current());
        getContentPane().applyComponentOrientation(rtl
                ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT);
        updateTexts();
        revalidate();
        repaint();
    }

    private void updateTexts() {
        setTitle(Lang.t("inst.title"));
        rbCustom.setText(Lang.t("inst.mode.custom"));
        rbPortable.setText(Lang.t("inst.mode.portable"));
        customDesc.setText(Lang.t("inst.mode.custom.desc"));
        portableDesc.setText(Lang.t("inst.mode.portable.desc"));
        portableNote.setText(Lang.t("inst.portable.note"));
        folderLabel.setText(Lang.t("inst.folder"));
        browseButton.setText(Lang.t("inst.browse"));
        cbDesktop.setText(Lang.t("inst.desktop"));
        cbMenu.setText(Lang.t("inst.menu"));
        cbFfmpeg.setText(Lang.t("inst.ffmpeg.install"));
        javaInfo.setText(Lang.f("inst.java", System.getProperty("java.home", "java")));
        cbLaunch.setText(Lang.t("inst.launch"));
        openFolderButton.setText(Lang.t("inst.btn.open"));
        backButton.setText(Lang.t("inst.btn.back"));
        cancelButton.setText(Lang.t("inst.btn.cancel"));
        progressLabel.setText(Lang.t("inst.step.extract"));
        updateFfmpegInfo();
        updateHeader();
        updateButtons();
    }

    private void updateFfmpegInfo() {
        boolean bundled = bundledFfmpegAvailable();
        cbFfmpeg.setEnabled(bundled);
        if (bundled) {
            cbFfmpeg.setSelected(true);
            String path = findOnPath("ffmpeg");
            ffmpegInfo.setText(Lang.t("inst.ffmpeg.available")
                    + (path != null ? " " + Lang.f("inst.ffmpeg.detected", path) : "")
                    + " " + Lang.t("inst.ffmpeg.notDetected"));
        } else {
            cbFfmpeg.setSelected(false);
            String path = findOnPath("ffmpeg");
            ffmpegInfo.setText(path != null
                    ? Lang.f("inst.ffmpeg.detected", path) + " " + Lang.t("inst.ffmpeg.unavailable")
                    : Lang.t("inst.ffmpeg.notDetected") + " " + Lang.t("inst.ffmpeg.unavailable"));
        }
    }

    private void updateHeader() {
        switch (currentCard) {
            case CARD_LANG -> {
                headerTitle.setText(Lang.t("inst.header.lang"));
                headerSub.setText(Lang.t("inst.sub.lang"));
            }
            case CARD_MODE -> {
                headerTitle.setText(Lang.t("inst.header.mode"));
                headerSub.setText(Lang.t("inst.sub.mode"));
            }
            case CARD_OPTIONS -> {
                headerTitle.setText(Lang.t("inst.header.options"));
                headerSub.setText(Lang.t("inst.sub.options"));
            }
            case CARD_PROGRESS -> {
                headerTitle.setText(Lang.t("inst.header.progress"));
                headerSub.setText(Lang.t("inst.sub.progress"));
            }
            case CARD_DONE -> {
                boolean portable = isPortable();
                headerTitle.setText(Lang.t(portable ? "inst.header.donePortable" : "inst.header.done"));
                headerSub.setText(Lang.t("inst.sub.done"));
            }
        }
    }

    private void updateButtons() {
        boolean running = CARD_PROGRESS.equals(currentCard);
        backButton.setEnabled(!CARD_LANG.equals(currentCard) && !running && !CARD_DONE.equals(currentCard));
        cancelButton.setEnabled(!CARD_DONE.equals(currentCard));
        nextButton.setEnabled(!running && !CARD_DONE.equals(currentCard));
        if (CARD_OPTIONS.equals(currentCard)) {
            nextButton.setText(Lang.t("inst.btn.install"));
        } else if (CARD_DONE.equals(currentCard)) {
            nextButton.setText(Lang.t("inst.btn.finish"));
        } else {
            nextButton.setText(Lang.t("inst.btn.next"));
        }
    }

    // ------------------------------------------------------------------
    // Navigation
    // ------------------------------------------------------------------

    private void showCard(String card) {
        currentCard = card;
        cards.show(cardPanel, card);
        if (CARD_OPTIONS.equals(card)) {
            updateOptionsVisibility();
        }
        updateHeader();
        updateButtons();
    }

    private boolean isPortable() {
        return rbPortable.isSelected();
    }

    private void onModeChanged() {
        if (!folderEdited) {
            folderField.setText(defaultFolder(isPortable()).toString());
        }
        updateOptionsVisibility();
    }

    private void updateOptionsVisibility() {
        boolean portable = isPortable();
        cbDesktop.setVisible(!portable);
        cbMenu.setVisible(!portable);
        cbDesktop.setEnabled(!portable);
        cbMenu.setEnabled(!portable);
        cbDesktop.setSelected(!portable);
        cbMenu.setSelected(!portable && !InstallCore.isWindows() && !InstallCore.isMac());
        cbMenu.setEnabled(!portable && !InstallCore.isWindows() && !InstallCore.isMac());
    }

    private void goNext() {
        switch (currentCard) {
            case CARD_LANG -> showCard(CARD_MODE);
            case CARD_MODE -> {
                if (!folderEdited || folderField.getText().isBlank()) {
                    folderField.setText(defaultFolder(isPortable()).toString());
                }
                folderEdited = false;
                showCard(CARD_OPTIONS);
            }
            case CARD_OPTIONS -> startInstall();
            default -> {
                // Rien à faire.
            }
        }
    }

    private void goBack() {
        switch (currentCard) {
            case CARD_MODE -> showCard(CARD_LANG);
            case CARD_OPTIONS -> showCard(CARD_MODE);
            default -> {
                // Pas de retour depuis la progression ou la fin.
            }
        }
    }

    private void onCancel() {
        if (CARD_PROGRESS.equals(currentCard) && worker != null && !worker.isDone()) {
            int answer = JOptionPane.showConfirmDialog(this, Lang.t("inst.confirm.cancel"), Lang.t("inst.err.title"),
                    JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            worker.cancel(true);
        }
        dispose();
        System.exit(0);
    }

    // ------------------------------------------------------------------
    // Options
    // ------------------------------------------------------------------

    private Path defaultFolder(boolean portable) {
        Path home = Path.of(System.getProperty("user.home"));
        if (portable) {
            return home.resolve("TurboFFMPEG-Portable");
        }
        if (InstallCore.isWindows()) {
            String local = System.getenv("LOCALAPPDATA");
            Path base = local != null && !local.isBlank() ? Path.of(local) : home.resolve("AppData").resolve("Local");
            return base.resolve("TurboFFMPEG");
        }
        if (InstallCore.isMac()) {
            return home.resolve("Applications").resolve("TurboFFMPEG");
        }
        return home.resolve(".local").resolve("share").resolve("TurboFFMPEG");
    }

    private void chooseFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(Lang.t("inst.folder"));
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false);
        String current = folderField.getText();
        if (current != null && !current.isBlank()) {
            Path p = Path.of(current);
            while (p != null && !Files.isDirectory(p)) {
                p = p.getParent();
            }
            if (p != null) {
                chooser.setCurrentDirectory(p.toFile());
                chooser.setSelectedFile(Path.of(current).toFile());
            }
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            folderEdited = false;
            folderField.setText(chooser.getSelectedFile().getAbsolutePath());
            Path chosen = chooser.getSelectedFile().toPath();
            Path name = chosen.getFileName();
            if (name != null && !"TurboFFMPEG".equalsIgnoreCase(name.toString())) {
                folderField.setText(chosen.resolve("TurboFFMPEG").toString());
            }
        }
    }

    private boolean bundledFfmpegAvailable() {
        return getClass().getResource("/payload/ffmpeg/ffmpeg") != null
                || getClass().getResource("/payload/ffmpeg/ffmpeg.exe") != null;
    }

    private static String findOnPath(String exe) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null) {
            return null;
        }
        boolean windows = InstallCore.isWindows();
        for (String dir : pathEnv.split(java.io.File.pathSeparator)) {
            if (dir.isBlank()) {
                continue;
            }
            Path p = Path.of(dir, windows ? exe + ".exe" : exe);
            if (Files.isRegularFile(p)) {
                return p.toString();
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Installation
    // ------------------------------------------------------------------

    private void startInstall() {
        String folderText = folderField.getText() == null ? "" : folderField.getText().trim();
        if (folderText.isEmpty()) {
            showError(Lang.t("inst.err.folder"));
            return;
        }
        Path target = Path.of(folderText).toAbsolutePath().normalize();
        try {
            if (Files.isRegularFile(target)) {
                showError(Lang.t("inst.err.exists"));
                return;
            }
            if (Files.isDirectory(target)) {
                try (var s = Files.list(target)) {
                    if (s.findAny().isPresent()) {
                        showError(Lang.t("inst.err.exists"));
                        return;
                    }
                }
            }
        } catch (IOException e) {
            showError(Lang.f("inst.err.copy", e.getMessage()));
            return;
        }

        InstallOptions options = new InstallOptions(
                isPortable() ? InstallOptions.Mode.PORTABLE : InstallOptions.Mode.CUSTOM,
                Lang.current(),
                target,
                cbDesktop.isSelected() && !isPortable(),
                cbMenu.isSelected() && !isPortable(),
                cbFfmpeg.isSelected() && bundledFfmpegAvailable(),
                cbLaunch.isSelected());

        showCard(CARD_PROGRESS);
        progressBar.setValue(0);
        progressLabel.setText(Lang.t("inst.step.extract"));

        worker = new SwingWorker<>() {
            @Override
            protected InstallCore.Result doInBackground() throws Exception {
                publish(Lang.t("inst.step.extract"));
                Path payload = selfArchive();
                Path ffmpegDir = null;
                if (options.installBundledFfmpeg()) {
                    Path temp = Files.createTempDirectory("turboffmpeg-install");
                    ffmpegDir = temp.resolve("ffmpeg");
                    Files.createDirectories(ffmpegDir);
                    for (String name : List.of("ffmpeg", "ffmpeg.exe", "ffprobe", "ffprobe.exe")) {
                        if (getClass().getResource("/payload/ffmpeg/" + name) != null) {
                            extractResource("/payload/ffmpeg/" + name, ffmpegDir.resolve(name));
                        }
                    }
                }
                return InstallCore.install(options, payload, ffmpegDir, Path.of(System.getProperty("user.home")),
                        (message, percent) -> {
                            setProgress(percent);
                            publish(message);
                            if (percent >= 0 && percent <= 100) {
                                progressBar.setValue(percent);
                            }
                        });
            }

            @Override
            protected void process(List<Object> chunks) {
                if (!chunks.isEmpty()) {
                    progressLabel.setText(String.valueOf(chunks.get(chunks.size() - 1)));
                }
            }

            @Override
            protected void done() {
                if (isCancelled()) {
                    return;
                }
                try {
                    InstallCore.Result result = get();
                    if (result == null) {
                        return;
                    }
                    installedDir = result.targetDir();
                    boolean portable = isPortable();
                    StringBuilder sb = new StringBuilder();
                    sb.append(Lang.f(portable ? "inst.done.bodyPortable" : "inst.done.body",
                            result.targetDir().toString(), result.launcher().toString()));
                    if (result.ffmpegInstalled()) {
                        sb.append("\n\n").append(Lang.t("inst.done.ffmpegCopied"));
                    }
                    doneArea.setText(sb.toString());
                    if (options.launchAfterInstall()) {
                        launchApp(result);
                    }
                    showCard(CARD_DONE);
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    showCard(CARD_OPTIONS);
                    showError(Lang.f("inst.err.copy", cause.getMessage() == null ? cause.toString() : cause.getMessage()));
                }
            }
        };
        worker.execute();
    }

    private Path selfArchive() throws IOException {
        try {
            var codeSource = InstallerWizard.class.getProtectionDomain().getCodeSource();
            if (codeSource == null || codeSource.getLocation() == null) {
                throw new IOException(Lang.t("inst.err.payload"));
            }
            Path archive = Path.of(codeSource.getLocation().toURI());
            if (!Files.isRegularFile(archive)) {
                throw new IOException(Lang.t("inst.err.payload"));
            }
            return archive;
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException(Lang.t("inst.err.payload"), e);
        }
    }

    private Path extractResource(String resource, Path destination) throws IOException {
        InputStream in = getClass().getResourceAsStream(resource);
        if (in == null) {
            throw new IOException(Lang.t("inst.err.payload"));
        }
        return InstallCore.copyResourceTo(in, destination);
    }

    private void launchApp(InstallCore.Result result) {
        try {
            List<String> command = new ArrayList<>();
            if (result.launcher().toString().endsWith(".bat")) {
                command.add("cmd");
                command.add("/c");
                command.add("start");
                command.add("");
                command.add(result.launcher().toString());
            } else {
                command.add(result.launcher().toString());
            }
            new ProcessBuilder(command).directory(result.targetDir().toFile()).start();
        } catch (IOException ignored) {
            // Le lancement automatique est un confort : l'utilisateur peut lancer l'application à la main.
        }
    }

    private void openFolder() {
        if (installedDir == null) {
            return;
        }
        try {
            Desktop.getDesktop().open(installedDir.toFile());
        } catch (Exception ignored) {
            // Ouverture de dossier non disponible.
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, Lang.t("inst.err.title"), JOptionPane.ERROR_MESSAGE);
    }
}
