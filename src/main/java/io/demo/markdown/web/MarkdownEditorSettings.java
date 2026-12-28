package io.demo.markdown.web;

import java.io.Serializable;

/**
 * Configuration of a {@link MarkdownEditorPanel}.
 * <p>
 * Feature flags only hide UI controls: the Markdown syntax is always parsed and
 * serialized, so turning a feature off never loses content.
 */
public class MarkdownEditorSettings implements Serializable {

	private static final long serialVersionUID = 1L;

	public enum Mode {
		VISUAL("visual"), SOURCE("source");

		private final String js;

		Mode(String js) {
			this.js = js;
		}

		public String js() {
			return js;
		}
	}

	private Mode mode = Mode.VISUAL;
	private boolean readOnly = false;
	private String placeholder = "Escriba aquí…";
	private boolean toolbar = true;
	private boolean blockEdit = true;
	private boolean table = true;
	private boolean codeBlock = true;
	private boolean taskList = true;
	/** shows the Visual / Markdown mode switch */
	private boolean modeToolbar = true;
	/** optional text shown instead of the mode switch (e.g. author and date) */
	private String header;

	public static MarkdownEditorSettings defaults() {
		return new MarkdownEditorSettings();
	}

	public Mode getMode() {
		return mode;
	}

	public MarkdownEditorSettings setMode(Mode mode) {
		this.mode = (mode == null) ? Mode.VISUAL : mode;
		return this;
	}

	public boolean isReadOnly() {
		return readOnly;
	}

	public MarkdownEditorSettings setReadOnly(boolean readOnly) {
		this.readOnly = readOnly;
		return this;
	}

	public String getPlaceholder() {
		return placeholder;
	}

	public MarkdownEditorSettings setPlaceholder(String placeholder) {
		this.placeholder = placeholder;
		return this;
	}

	public boolean isToolbar() {
		return toolbar;
	}

	public MarkdownEditorSettings setToolbar(boolean toolbar) {
		this.toolbar = toolbar;
		return this;
	}

	public boolean isBlockEdit() {
		return blockEdit;
	}

	public MarkdownEditorSettings setBlockEdit(boolean blockEdit) {
		this.blockEdit = blockEdit;
		return this;
	}

	public boolean isTable() {
		return table;
	}

	public MarkdownEditorSettings setTable(boolean table) {
		this.table = table;
		return this;
	}

	public boolean isCodeBlock() {
		return codeBlock;
	}

	public MarkdownEditorSettings setCodeBlock(boolean codeBlock) {
		this.codeBlock = codeBlock;
		return this;
	}

	public boolean isTaskList() {
		return taskList;
	}

	public MarkdownEditorSettings setTaskList(boolean taskList) {
		this.taskList = taskList;
		return this;
	}

	public boolean isModeToolbar() {
		return modeToolbar;
	}

	public MarkdownEditorSettings setModeToolbar(boolean modeToolbar) {
		this.modeToolbar = modeToolbar;
		return this;
	}

	public String getHeader() {
		return header;
	}

	public MarkdownEditorSettings setHeader(String header) {
		this.header = header;
		return this;
	}

	private String headerName;
	private String headerTimestamp;
	/** key (normally the user id) that selects the avatar shown in the header */
	private long headerAvatarKey;

	/** structured header: avatar + name + timestamp (falls back to {@link #getHeader()}) */
	public MarkdownEditorSettings setHeaderUser(String name, String timestamp, long avatarKey) {
		this.headerName = name;
		this.headerTimestamp = timestamp;
		this.headerAvatarKey = avatarKey;
		return this;
	}

	public String getHeaderName() {
		return headerName;
	}

	public String getHeaderTimestamp() {
		return headerTimestamp;
	}

	public long getHeaderAvatarKey() {
		return headerAvatarKey;
	}

	public boolean hasHeaderUser() {
		return headerName != null && !headerName.isBlank();
	}

	/** JSON fragment with the feature flags understood by the JS adapter. */
	String featuresJson() {
		return "{\"toolbar\":" + toolbar + ",\"blockEdit\":" + blockEdit + ",\"table\":" + table + ",\"codeBlock\":"
				+ codeBlock + ",\"taskList\":" + taskList + "}";
	}
}