<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# Mercurial Port Changelog

## [Unreleased]

## [1.3.0] - 2026-11-30
### Added
- Untracked files show `+N` with their line count, in pink to tell it apart from the `hg diff`
  counts; directory and status bar totals include these lines.

## [1.2.1] - 2026-11-17
### Fixed
- Switching from a file to its diff with `F4` could leave the file's text on screen over the diff,
  with artifacts when scrolling.

## [1.2.0] - 2026-11-11
### Added
- **`Changesets` can show a review the way Upsource does.** Choose `Upsource review` under
  `Changesets are built by:` in the settings: the file list, the `+N −M` counts, the review marks and
  the diff then follow Upsource's rules, where a change is hidden only when it came from a merge that
  changed the file on both sides.

## [1.1.0] - 2026-11-10
### Added
- **A limit on branch size for `Base` and `Changesets`.** A branch with more revisions than the
  limit set in the settings, 100 by default, is not loaded in these modes; `Uncommitted` and
  `Merge` still work for it. 0 turns the limit off.

### Changed
- **The branch field in Hg Changes suggests branches**: `default` and every open branch not yet
  merged into it, filtered as you type. Any branch or revision can still be typed.
- **The branch name applies by itself** once it matches a known branch, shortly after typing stops;
  any other text applies on `Enter`, on picking a suggestion or on leaving the field.
- **`hg` runs with `HGPLAIN`.** Colour, `noprefix`, aliases, `[defaults]` and translated messages
  in the user's hgrc no longer change the output the plugin reads.
- **A canceled or timed-out `hg` call is reported as such.** A command server that times out is no
  longer retried as a separate process, and a canceled call starts no `hg` at all.
- **Clearing the encoding in the settings means the system encoding**, and an unknown encoding is
  rejected before any other setting is saved.
- **Commands waiting for a busy command server are served in arrival order** and start as soon as
  a server frees up. A command interrupted while its server starts runs no `hg`, and closing the
  project leaves no server behind.
- **`Base` and `Changesets` modes pass the selected revisions as a short revset**, so a branch with
  thousands of revisions no longer fails to start `hg`.
- **Review marks are kept for the last 1000 files marked on each branch**, and the manual revision
  selection for the 8 most recently used branches, instead of piling up in the project's workspace.

### Fixed
- **`Changesets` mode** keeps the files of a changeset that touches a path starting with `@`, no
  longer diffs the whole repository for revisions whose changes cancel out, and keeps removed or
  added lines that start with `--` or `++` when rolling the branch's patches back.
- **`Base` mode lists nothing when the branch's own revisions touched no files**, instead of every
  file merged in from elsewhere.
- **A copied file's diff no longer takes the changes of the file it was copied from**, a file
  emptied on the branch gets its old content back on the left, and paths containing ` b/` are read
  correctly.
- **A failed `hg diff` no longer marks modified files as unchanged** and hides them.
- **Quick edits no longer bring back stale `+N −M` and lose review marks** when two recounts
  overlap.
- **A load finished after the comparison changed no longer fills the list with the old files**,
  such as after clearing the branch name in `Merge` or `Branch` mode.
- **`F4` before Hg Changes has loaded opens the diff at the caret**, and a diff asked for before a
  failed load is no longer opened by a later one.
- **`Always Select Opened File` keeps the TODO that was opened selected**, instead of jumping to
  the first TODO of the same file.
- **A folder's reviewed count includes unchanged files**, matching its gray colour.
- **Hg File History follows the editor reliably**: switching back to a file quickly no longer
  leaves another file's history on screen, and showing the window picks up the file opened while
  it was hidden.
- **`Open` in Hg File History works for revisions from before a rename** and reports a failure in
  the status line.
- **History diffs from different repositories get tabs of their own.**
- **Hg Export saves outside files with the same name side by side** instead of overwriting one
  with the other.
- **Closing Hg Changes or Hg File History stops their background work.**

## [1.0.10] - 2026-11-10
### Changed
- **`F4` switches between a file and its diff the way Git does.** A jump from a diff, such as
  `Go To Declaration`, opens the plain file, and the diff always opens in a diff tab of its own.
  `F4` in a diff opens the file, and `F4` in a file changed in the current comparison opens its
  diff at the caret line and column, in `Changesets` mode too, where the line is carried over to
  the revision text. `Jump to Source` is back on the diff toolbar.

### Removed
- **`Open Diff Instead of File`**, along with the diff shown in the file's own tab. Such a tab
  looked like the file, and `Go To Declaration` and a second `F4` did not work in it.

## [1.0.9] - 2026-10-26
### Changed
- **A review mark belongs to the change that was reviewed.** A mark is kept per branch and per
  diff of the file: a file that changes after review shows unreviewed again, and editing it back
  restores the mark. An untracked file is followed by its content. Switching to another branch
  shows that branch's own marks, and returning brings the old ones back; the four most recently
  used branches keep their marks. A diff that only moved because of changes merged in from
  elsewhere keeps its mark. `Clear Reviewed` clears the current branch only. Marks made by
  earlier versions are dropped.
- **A folder turns gray once all its files are reviewed**, the way a file does. Files hidden by
  the filters count too, and an unchanged `♦` file counts as reviewed.
- **`F4` from a diff tab opens the file in the preview tab.** Going back and forth between a file
  and its diff takes turns in a single preview tab instead of leaving the file pinned, and the
  caret lands on the same line and column, from either side of the diff. In diffs that `F4`
  toggles, `Show File` takes the place of `Jump to Source` on the diff toolbar, the diff in the
  file's own tab included, where `F4` now always swaps back to the file.
- **`Open Diff Instead of File` shows the diff in the file's own tab.** A jump made from a diff
  opens one tab, not two, and the line jumped to is where the diff opens. `F4` swaps that tab
  between the diff and the file and carries the line over.
- **`Open Diff Instead of File` only answers a jump made from a diff.** `Go To Declaration` and its
  kin take a changed file to that file's diff, while Project View, Find Usages, a stack trace or a
  double click in the change list open the file itself. A jump inside a diff's own file stays in
  the file as before, and a file that is already open keeps the tab it has.
- **`+N −M` is recounted as a file is written**, without waiting for `Refresh`. Only the files
  that changed are counted, a save of many files at once costs a single `hg` run, and a file
  edited back to what the base holds turns into `♦` on its own.
- **A change made outside the list reaches the window.** An `hg update`, `revert` or commit run
  from a terminal, or an edit of a file the list does not hold yet, now reloads the list instead
  of leaving it as it was until `Refresh`. What is worth a reload is decided by Mercurial, not
  guessed from the path, so a build writing over its output leaves the window alone.
- **The revision strip is a list now.** Rows are selected the way a list's rows are — click,
  Shift-click, Ctrl-click, arrows — and a click on a revision's text selects its row instead of
  switching the checkbox. The checkbox is switched by a click on the checkbox itself or by Space,
  and the new state goes to every selected row at once.
- **The revision strip keeps every click.** A revision unchecked while the list was still
  reloading no longer comes back, and the choice stays as made.
- **The change list no longer complains at shutdown.** A file change arriving while the project was
  closing left an `Already disposed` error in the log.

## [1.0.8] - 2026-09-11
### Added
- **`Merge` mode**: compares the branch against the last revision of the parent branch merged
  into it, rather than against the point the branch started from. Everything the parent branch did
  up to that merge stands on both sides and never enters the diff, so a branch kept up to date with
  repeated merges reviews as cleanly as one without them, and a file a merge brought in but the
  branch never touched is not listed at all. Both sides are real states of the file, so the right
  side is the file on disk and every IDE feature works in it. The parent branch is named in the
  field next to the mode.
- **`Changesets` mode**: shows what the selected changesets did rather than what the branch looks
  like now. Every file is compared on its own — from the state right before its first change to
  what those changesets made of it — so work merged in from other branches stays out of the diff.
  The right side is built from the changesets, not read from disk, so uncommitted edits are not
  shown and `Undo Changes` is disabled.
- **Revision strip under the file list** (branch modes, toolbar toggle `Revisions`): the branch's
  revisions as checkboxes, merges off by default. Unchecking a revision drops its files from the
  list and moves the comparison base; the choice is kept per branch, `Reset` returns to the
  default, and the strip's height is dragged with a splitter.
- **`Ignore line ending changes` option** (settings, on by default): counts `+N −M` with
  `hg diff --ignore-space-at-eol`, so a file saved with LF instead of CRLF does not read as
  rewritten whole.
- **How the `Changesets` diff is built is set in the settings** (`Settings → Tools → Mercurial
  Port`): whether a fragment the branch touched is shown whole — the way a review server shows it,
  merged-in lines inside it included — and which engine draws the boundary of that fragment. What
  the branch itself changed is always found without ignoring anything, so a change of indentation
  alone never falls out of the diff.
- **`Open Diff Instead of File` option** (⋮ menu, off by default): a navigation that lands on a file
  the branch changed leads to that file's diff instead, with the caret's line carried over. Known
  limitation: the option cannot yet tell where the navigation came from, so it turns every arrival
  at a changed file into a diff. Leave it off unless that is what you want.
- **`Jump to Source` switches between a file and its diff both ways.** In the diff of a changed file
  it opens the file, in a changed file it opens the diff, and the caret's line goes along in either
  direction, on a tab that is already open as well as on a new one. The key is the one the IDE
  already uses for `Jump to Source`, and everywhere else that key keeps doing what it always did.
- **An open diff redraws itself when its file changes**, whether the file was edited in the IDE or
  outside it, and the TODO list is rescanned along with it. Only the files that changed and already
  have a diff open are redrawn; the list itself is still reloaded by `Refresh`.
- **Read-only hg commands go through a command server** (`Settings → Tools → Mercurial Port`, on by
  default, can be turned off): keeps `hg serve --cmdserver pipe` alive per repository and sends
  queries to it instead of starting `hg` anew for each one, which is where most of the time of
  loading a branch used to go. Commands that write are always run on their own, and a query falls
  back to a plain run whenever a server is unavailable.
- **`Server processes per repository` option** (settings, one by default): one process answers one
  query at a time, so queries that would have run side by side queue up on it. Raising the number
  brings that parallelism back at the price of about 45 MB per process.

### Changed
- **A click on a file in the list no longer gets lost.** A click that shifts by a pixel counts as a
  click, and a click on a file inside a multi-file selection opens its diff. Walking the list
  quickly opens the diff of the file the selection landed on, even when the list rebuilds meanwhile.
- **The IDE decides how the diff tabs behave.** A diff is now opened the way any other file is, so
  the preview tab and its settings work on it: with the preview tab on, walking the list reuses one
  tab, and with it off every diff stays open, exactly as the IDE does elsewhere. The plugin no
  longer keeps a tab slot of its own and no longer closes tabs behind the user, and the tab is
  opened without taking the focus away from the list. The file history follows the same rules and
  reuses the tab of a revision range instead of opening a new one every time.
- **A failed export is reported.** Files the export could not copy, and a target folder it could not
  create, are named in the final message instead of silently lowering the copied count. The copying
  itself now runs in the background, so exporting to a network folder no longer freezes the IDE.
- **A collapsed folder stays collapsed.** Refreshing the list, changing the filters and marking a
  file reviewed no longer expand the whole tree again; folders appearing for the first time are
  still shown expanded, and the first load of a list opens everything as before.
- **Every mode opens faster.** The branch, the revision list and the revision descriptions a load
  begins with are now asked of `hg` in parallel instead of one after another, and the `+N −M` counts
  arriving afterwards update the list in place: the tree is no longer rebuilt and its folders are no
  longer expanded a second time, so the expansion and the selection stay exactly as they were.
- **A failed `Undo Changes` is always reported.** A revert that produced no error text — `hg` that
  could not be started or was terminated — used to end in a silent refresh, as if it had succeeded.
- **`Show Untracked` is remembered between sessions,** the way the other switches of the ⋮ menu
  already are.
- **A stuck `hg` no longer hangs the tool window for good.** A command waiting for input, for a lock
  or for an unreachable network path used to hold its background thread forever, and a tool window
  that collected enough of them stopped answering at all. Such a command is now given a limit,
  terminated once it runs out, and reported as terminated.
- **A failed `hg` says what failed.** "Mercurial is not installed" and "Mercurial refused the
  command" used to read the same; they are now told apart in the status line and in the error
  dialogs, and every failure is written to the IDE log with the command that caused it.
- **The file history no longer answers with someone else's repository.** Switching files quickly
  could leave the history pointing at the repository of a file whose loading was already cancelled,
  and a cancelled request could put its error into the status line instead of the current one.
- **The `+N −M` counter no longer miscounts.** A changed line that begins the way a diff header does
  — the `--` of an SQL or Lua comment, for instance — is counted as the change it is, and a binary
  file no longer contributes a count of its own encoded data.
- **A repository next to one with a matching name prefix is no longer mistaken for it.** A file from
  `repo-old` used to be read as a file inside `repo`, showing under a path that does not exist there.
- **Extending the selection no longer opens anything.** `Shift` with the arrows, and `Ctrl` or
  `Shift` with a click, used to open the diff of every file the selection passed over; picking files
  for a group action now leaves the editor alone. A single selected file opens its diff as before.
- **Open diffs are rebuilt in place when the comparison changes.** Switching the mode or the
  selected revisions redraws the diffs already open instead of leaving them stale; a file that the
  new comparison does not touch quietly turns back into a plain editor.
- **The `Export Open Files to Total Commander` action is gone.** `Export Open Files to Folder` does
  the copying; opening the folder is left to the file manager of choice.
- **Options that are not about the file list moved from the ⋮ menu to the settings page**
  (`Settings → Tools → Mercurial Port`): the status letter in editor tab titles and ignoring line
  ending changes when counting ±. The ⋮ menu keeps what changes the list itself, plus a shortcut
  to the settings. Both options return to their defaults once — they are now kept per IDE rather
  than per project.
- **A renamed file says where it came from once**: the row carries `← OldName`, and the tooltip no
  longer repeats it.
- **Hg File History diffs the selected revisions as one change** — from the parent of the oldest
  selected revision to the newest. Comparing exactly two selected revisions against each other is
  gone: the list gave no hint of what was being compared with what.
- **Reloading the list twice in a row no longer leaves the older answer on screen.** Switching the
  mode, changing the selected revisions or hitting `Refresh` again started a second load whose
  result could arrive first and be overwritten by the one it replaced.
- **The `+N −M` counters always belong to the list they are shown next to.** A reload that ended in
  an error or in an empty list left the previous counting running, and its numbers landed on the new
  files, marking some of them as unchanged. The summary line no longer gets stuck on `counting ±…`
  either, and it is now updated in the `TODO` list as well.
- **The toolbar stays disabled until every background task is done.** A revert finishing during a
  reload used to enable the buttons while the reload was still running.

### Removed
- **The `Show Hg Changes and Hg File History diffs in one tab` option.** How many tabs a diff takes
  is decided by the IDE and its preview tab now, so there is nothing left to choose.
- **`Own Changes Only` toggle.** With merges out of the reviewed set and revisions switchable one
  by one it had nothing left to hide, and it could drop a file whose changes had reached the
  parent branch by another route.

### Fixed
- **The `Base` mode no longer drags in whole other branches when the branch contains merges.** The
  branch's own revisions were looked for by walking away from the branching point, which only
  holds while the branch was started off its parent branch; branch membership is now read from the
  revisions themselves.
- **Renamed files are counted under their new name even when the path has a space in it**: the
  destination is read from `rename to` / `copy to` instead of the `diff --git` header.
- **`Show Untracked` works in the `Base` mode.** Untracked files are in no revision, so limiting
  the list to the branch's files dropped every one of them. In `Changesets` the toggle is hidden —
  between two revisions there are no untracked files.

## [1.0.7] - 2026-08-31
### Added
- **`Own Changes Only` toggle** (toolbar, its own group after `Filter`) for the
  `Base` mode: keeps only the files the branch really left content of its own in. A merge
  revision lists a file whenever both sides touched it — even when the merge took the parent's
  version whole and the branch's own edits had already been reverted. Such a file showed up as
  changed with the parent's `+N −M` against it. The toggle intersects the branch's own files with
  those that really differ from the merge point (`hg diff --git --rev <merge base>`), which drops
  them. Off by default: the unfiltered list is the one Upsource shows.

### Changed
- **Hg File History shows a wrapped tooltip instead of the inline expansion.** `Message` is the
  rightmost column of a narrow tool window, and the platform's expandable item continued the cell
  as one line to the right — off the screen, so the message could only be read by widening the tool
  window. Truncated cells now show the full text as a fixed-width block, wrapped by words and
  dropped below the row from the left edge of the table.
- **Hg File History follows diff tabs too.** A diff is not a file on disk, so the panel used to
  ignore it: opening a file from a diff and coming back to the diff tab left the history showing
  the file that was visited in between. The source file of a diff tab is now taken from
  `HgDiffTabManager`, the same way Hg Changes does it for `Always Select Opened File`.
- **`Always Select Opened File` now follows diff tabs too.** A diff is not a file on disk, so
  switching to one left the list pointing at whatever was selected before — exactly when the
  highlight matters, since a diff tab is where a review is read. `HgDiffTabManager` now remembers
  which file each of its tabs shows, and the row is selected for both.

### Fixed
- **Opening a diff no longer flashes an open editor tab and steals the focus.** The previous diff
  tab was closed before the new one appeared, and closing the selected tab moves the editor to its
  neighbour — if that neighbour was the very file being reviewed, it flashed by and took the focus.
  The new diff is now shown first and the old tab closed after it, so nothing else is ever selected
  in between. The focus is also parked back in the file list once the platform is done moving tabs
  around, which covers the case where the editor area has to be created from scratch.
- **The focus lands in the file list even when the diff was requested from the toolbar.** Where it
  goes is no longer read from whoever held it at that moment: toolbar buttons do not take the focus,
  so after switching to an open file and pressing `Show Diff` the "restore what was there" rule
  handed the focus straight back to that file. The requesting panel now names the list to return to.

## [1.0.6] - 2026-08-20
### Fixed
- **Hg File History loads in seconds, not minutes.** The `hg log` template asked for
  `{file_copies}`, which makes Mercurial detect copies in every revision — a manifest comparison
  costing a fraction of a second each, so a long history took minutes. The old name is now looked
  up only where it is actually needed —
  when `hg cat` does not find the file under its current name — with a single `hg debugrename` per
  rename found, cached for the session. Renames in the diff still resolve; the list no longer pays
  for them on every load.
- **Switching editor tabs no longer starts an `hg log` per tab**: a request that follows the editor
  waits 300 ms for the switching to stop. Walking through a dozen tabs used to spawn a dozen
  Mercurial processes, of which only the last one mattered.

### Added
- **Status letter in editor tab titles** — `Foo.cs [M]` — from the same list Hg Changes shows, so a
  file you navigate into during a review says by itself whether it is part of the change (and in
  which way: `M`, `A`, `R`, `?`, `♦`). Letters follow the panel's comparison mode and are refreshed
  with it; `Status Letter in Editor Tabs` in the ⋮ menu turns them off. No `hg` is run for a tab
  title — the panel publishes its list, the tabs only read it.
- **`Always Select Opened File`** in the ⋮ menu, next to `Mark Reviewed on Open`: the row of the
  file opened in the editor is selected and scrolled to, so a file jumped to mid-review is visibly
  either part of the change list or not. Selection only — no diff is opened and no review mark is
  set; when the file is not in the list the selection is cleared, so a stale highlight cannot be
  mistaken for "this file is changed". Off by default.

## [1.0.5] - 2026-08-19
### Removed
- **`Branch changes vs parent HEAD` is gone.** Comparing the branch's own files against the parent's
  current head shows other people's edits to those files inverted — as if the branch deleted their
  work — and the question it answered ("what will I bring into the parent") is answered honestly by
  a merge or a rebase, not by a diff. Review is done from the branching point anyway.

### Fixed
- **The mode combo now reaches the right edge**, in line with the `Filter`/`Exclude` fields under it.
  The holder of the branch field stayed in the row when the field itself was hidden, and an empty
  `FlowLayout` still takes its own padding — the combo ended ~10 px short in every mode but
  `VS branch`.

### Changed
- **Comparison modes are named after their base**: `Uncommitted`, `Base`, `VS branch`. `Branch
  changes (since branch point)` said in five words what `Base` says in one, and with the middle mode
  gone the prefix "Branch changes" distinguished nothing. The tooltips still carry the details.
- **Review marks are dots, not eyes**: a 12 px outlined circle for a file still to look at, a filled
  one for a reviewed file (and for a directory whose files are all reviewed). An eye said "look",
  which is what the row itself does — the column is about the mark.
- **`Show Untracked` is a crossed-out eye** instead of the "ignored file" icon it borrowed from VCS.
  The platform has no slashed eye, so it is drawn over `General.Show`.
- **`Clear Reviewed` moved from the toolbar into the ⋮ menu**, at the top and separated from the
  panel's toggles. Next to `Refresh` and `Undo Changes` it was a third curved arrow, and a command
  that drops the whole review sat one misclick away from the button that reloads the list.
- **The user interface is in English**, all of it: toolbar and gear items, the comparison-mode
  tooltips, the revert confirmation, export dialogs, status texts and the settings page. CLAUDE.md
  now states the rule — identifiers, comments, UI strings and the changelog are English; comments
  written before the rule are translated as their files are touched.
- **Hg File History shows the day, not the timestamp.** `{date|isodate}` carries the time and the
  UTC offset, which took half the column's width and told revisions apart about never; the full
  value is now a tooltip on the cell and the column is narrow (`Rev` is untouched).
- **README describes what the plugin does**, not how it does it, and follows a fixed structure: what
  the plugin is, the features that matter, requirements, installation, licence. The comparison modes
  are listed by the question each answers; revsets, cache sizes, settings keys and class names are
  gone, and so are the build instructions (they live in CLAUDE.md). Behaviour changed in 1.0.4 is
  reflected — branch modes list the branch's own files only and renames are a single row — selecting
  two revisions in Hg File History is spelled out as a Ctrl/Shift click, and reverting files, which
  the rewrite had reduced to one word in a list, is described again.
- The plugin is documented on its own terms: where the code came from is no longer mentioned in the
  README, CLAUDE.md, the plugin description or the class comments, since the two have diverged far
  enough that the comparison only misleads. Released changelog entries keep their wording.

## [1.0.4] - 2026-08-18
### Fixed
- **Branch modes list the branch's own files only — the same set Upsource shows.** Comparing against
  the branching point is right, but everything the parent branch changed before being merged in also
  differs from that point, and the list grew by an order of magnitude over what the review holds.
  The file set is now taken from the revisions of the branch itself
  (`only(., max(ancestors(.) and branch(p1(first(branch(.))))))`) and the status output is filtered by
  it. A merge revision contributes only the files edited while merging, so conflict resolutions stay
  in the list and merely merged-in files stay out. `Branch changes vs parent HEAD` is filtered the
  same way — it now answers "my files against the parent branch as it is now" instead of dumping
  every change the parent has accumulated. An unrestricted comparison is still available through
  `vs branch`.

- **Double-clicking a directory no longer collapses and instantly re-expands it.** The tree column of
  a `TreeTable` hands its mouse events to the tree itself, which already toggles the node on a double
  click; the panel toggled it a second time. The panel's own toggle is kept for the other columns,
  where the event never reaches the tree.

### Changed
- **Comparison modes say what they compare against.** `Entire Branch (vs Parent)` and
  `Vs Parent Branch HEAD` differ only in the base revision — a fixed branch point against a parent
  head that moves with every commit of a colleague — and neither title said so. They are now
  `Branch changes (since branch point)` and `Branch changes vs parent HEAD`, each carrying a tooltip
  (on the list item and on the combo itself) that explains what the mode answers and that the list
  is limited to the branch's own files. The status line under the toolbar says `vs Branch point:`
  instead of `vs Parent:` for the same reason.

### Added
- **Renames are shown as renames.** `hg status` is asked for copy sources (`--copies`), and the
  removal of the old path plus the addition of the new one are folded into a single row marked `→`,
  with the source file name next to it and the full old path in the tooltip. The diff compares the
  file against its content under the old name in the base revision, so a moved file no longer reads
  as a deletion plus a wholly new file. A copy whose source is still present stays an addition but
  is diffed against the source too. Reverting a rename reverts the source path as well.

## [1.0.3] - 2026-08-07
### Added
- **Landing on a file marks it reviewed.** Selecting a row is what counts as reviewing it, so a
  single click *and* arrow-key navigation both show the diff and tick the eye — the review advances
  without a separate keystroke per file. `Mark Reviewed on Open` in the ⋮ menu (next to
  `Show ± Column`) turns the marking off and leaves the diff; on by default.
- Arrow navigation is debounced by 250 ms, so holding the key down to reach a file does not mark
  every row on the way — nor spawn an `hg cat` per row, of which only the last would be used.
  Mouse clicks stay immediate.

- **Base revision content is cached and prefetched.** `hg version` alone takes ~265 ms — that is
  Mercurial starting up, before any work; every `hg cat` pays it while the file read itself is free.
  Content of a revision never changes, so it is kept in an LRU cache (`HgContentCache`, negative
  answers included), and the neighbouring rows are read ahead, which makes the next diff ready
  before the arrow key is pressed. The cache is dropped on every refresh: the base revision is
  written symbolically (`.`) and points at different content after a commit.

### Changed
- Reviewed files are greyed out, not merely un-bolded — the same treatment as files with no real
  changes, since both are rows there is nothing left to do about.
- **Double click opens the file and no longer pulls the diff back on top.** The diff requested by
  the first of the two clicks is cancelled, so the editor ends up on the file instead of bouncing
  file → diff. The diff still opens if the two clicks are far enough apart to not read as a double
  click; avoiding that entirely would need a delay on every single click.
- Tree selection survives a rebuild: marking a file reviewed re-renders the whole tree, which used
  to drop the selection on every step of a review.

### Removed
- Hg Changes no longer follows the active editor. Closing the file and its diff made the editor fall
  back to a neighbouring tab, which the panel read as a deliberate open and answered with yet another
  diff — reopening what had just been closed. Nothing drives the panel now except the panel itself.
  `HgChangesService` and `ChangeLookup` went with it.
- `HgChangesPanel` shrank from ~1200 lines to ~900: everything that is not UI moved out of it.
  Parsing of `hg` output lives in `hg` (`HgStatusParser`, `HgDiffStatParser`, `HgLogParser`,
  `HgPaths`), review marks in `changes/ReviewState` behind a `ReviewedPathsStore`, settings keys in
  `changes/ChangesSettings`, filtering in `changes/PathFilter`, status-bar strings in
  `changes/StatusTextFormatter`, and the three cell renderers plus ellipsis fitting in
  `changes/ChangesTreeRenderers` and `changes/TextFitter`. Behaviour is unchanged; the point is that
  none of it could be covered by a test while it sat inside a Swing component.
- `HgFileHistoryPanel` and `FileExporter` use the shared `HgPaths`/`HgLogParser` instead of their own
  copies of path relativization and log parsing.
- `HgOutputDecoder.decode` takes an optional explicit fallback charset, so decoding can be tested
  without a running IDE; `HgSettings.fallbackEncoding` degrades to the system default when no
  application is available instead of throwing.
- Magic numbers in the panel became named constants (column widths, debounce and TODO poll delays,
  the revert confirmation preview limit), and `TodoParser`'s binary-file guard is now spelled
  `'\u0000'` — the raw character in the source was indistinguishable from a space.

### Added
- Test suite (94 JUnit tests) covering the extracted logic: status/diff/log parsing, encoding
  fallback and BOM handling, path normalization, the tree builder (directory collapsing, ordering,
  aggregates), review marks, filters, TODO scanning and ellipsis fitting. `./gradlew test` needs
  network access on a clean checkout — junit and the platform test framework are not vendored.

## [1.0.2] - 2026-08-06
### Fixed
- Hg Changes listed no removed files: `hg status` was called with `-ma` only, so every `R` entry was
  dropped and a branch showed fewer files than the same review on Upsource. Files deleted outside hg
  (`!`) are listed too, and share the red status colour with `R`.

## [1.0.1] - 2026-08-06
### Changed
- The plugin is called **Mercurial Port** in the IDE: Plugin Verifier rejects a descriptor whose name
  contains a JetBrains product name, and `hgrider` contains `rider`. The repository, the artifact and
  the zip keep the old name.
- Packages moved from `com.github.narzaru.hgrider` to `com.narzaru.mercurial`, and the plugin id with
  them. The IDE therefore treats this as a different plugin — uninstall the previous one.
- Settings page is now titled `Mercurial Port` (`Settings → Tools`).
- Stored setting keys, action ids and the distribution name follow the rename too: `hgrider.*` keys
  became `mercurial.*` and the artifact is `mercurial-port-<version>.zip`. Review marks, filters and
  the fallback encoding are therefore reset once — acceptable, the plugin has a single user.

## [1.0.0] - 2026-08-05
### Added
- **One diff tab for the whole plugin** (`HgDiffTabManager`): Hg Changes and Hg File History used to keep
  a reusable tab each, so two diffs ended up on screen at once. The manager owns the tab, reuses it by
  content key, closes the previous one and falls back to a plain `openFile` when the editor has no tabs
  at all (with `focusEditor = false` the platform shows nothing in that case). A setting in
  `Settings → Tools → hgrider` switches back to a tab per window; sharing is on by default.
- Hg Changes: `Show Unchanged` toggle next to `Show Untracked` — files that ended up in the list without
  real changes are now hidden by default; the state is remembered per project.
- Hg Changes: the full path is shown in a tooltip for rows the renderer truncated with an ellipsis (and
  only for those). `TreeTable` has to be registered in `ToolTipManager` and asked via
  `getToolTipText(MouseEvent)` — a tooltip set on the reused renderer component is served from the wrong row.
- **Configurable encoding for hg output** (Settings → Tools → hgrider, also reachable from the Hg Changes
  ⋮ menu). Output is read as UTF-8 first and falls back to this encoding per line, so commit messages
  written in cp1251 are no longer rendered as question marks. Defaults to the OS ANSI codepage
  (`sun.jnu.encoding`) instead of `Charset.defaultCharset()`, which is UTF-8 on modern JDKs.
- **Review marks** in the Hg Changes tool window: a narrow eye column marks a file as reviewed.
  Click the eye (or press `Space` on the selection) to toggle, `Clear Reviewed` resets everything,
  and a `Reviewed: n/m` counter shows progress. Marks are stored per project and survive refresh/restart.

### Changed
- Hg Changes: `Open All` removed; `Clear Reviewed` uses `AllIcons.General.Reset` (a circular arrow reads as
  "reset the marks", unlike the previous uninstall icon); the `Filter/Exclude` row is hidden by default and
  its state is restored from settings alone — a non-empty saved filter no longer forces the row open.
- **Hg File History header now matches Hg Changes**: an icon toolbar (Refresh / Show Diff / Open) instead of
  buttons, small non-bold title and status in one row. `Diff Mode` is gone entirely (the enum with it) —
  one selected revision diffs against its parent, two selected revisions diff against each other, and
  comparing against the working copy is Hg Changes' job. The `Pin` checkbox is gone as well.
- The settings page is built with the UI DSL instead of `FormBuilder`: an `<html>` `JBLabel` without an
  explicit width lays out as a single line and ran past the dialog border. Long explanations now sit in
  `comment` under the field they describe.
- Hg File History: double click no longer opens the revision's file — every click just shows the diff.
  Extracting a revision stays available from the toolbar.
- **Hg Changes is now an Upsource-style tree** instead of a flat table: files are grouped into folders,
  single-child folder chains are collapsed into one row (`Cad.Toolware.Tests/RayTracing`), every file
  shows `+N −M`, and folders aggregate the counts plus a `reviewed/total` badge.
- The header is compact: an icon toolbar (Refresh / Undo / Clear Reviewed / Files / TODO / Untracked /
  Unchanged / Filter) that wraps instead of clipping, a mode combo box, hideable Filter/Exclude fields,
  and a single-line branch + summary row (`N files +A −R · X/N reviewed`).
- Exact per-file line counts come from `hg diff --git` (parsed once), which also replaces the previous
  `hg diff --stat` call used to detect files with no real changes.
- **Hg File History follows the active editor**: the panel is no longer empty until the context-menu
  action is used — it loads the history of the file currently open in the editor. Nothing is queried
  while the tool window is hidden.
- Hg File History reuses a single diff tab as well, titled with the file name only.
- **Hg File History click behaviour matches Hg Changes**: a click on a revision opens the diff
  (`Ctrl+double-click` is gone).
- Diffing a revision in Hg File History shows exactly what that revision changed: the left
  side is the file at the revision's first parent (`{p1rev}`), not at the next row of the log, which are
  different revisions for merges. Renames are followed — the parent side is read under the pre-rename
  path — and a revision that adds or deletes the file renders an empty side instead of an error dialog.
  Repeated clicks on the same revision reuse the open tab, and stale results from fast clicking are dropped.
- The "added" side of a history diff is an empty document of the same file type rather than
  `DiffContentFactory.createEmpty()`: with `EmptyContent` the tab refused to open for the revision that
  created the file (an initial commit, which has no parent, so the whole left side is empty).
- A failing `hg cat` now reports Mercurial's own stderr in the Hg File History status line (and the log)
  instead of silently doing nothing; the status line also shows which two sides are being compared.
- Hg File History no longer follows the editor onto its own diff tabs or onto the temporary file extracted
  by "Open": it only follows real files on disk, and editor selection changes caused by the panel itself
  are ignored. Previously opening a diff (or closing the previous one) made the panel reload the history
  of another file — the list flickered and emptied, the selected revision was lost, and the next
  `Open Diff` silently did nothing. Hg Changes suppresses the same following around its own diff tabs
  (`HgFileHistoryService.suppressFollow`), since closing a diff tab makes the editor select a neighbouring
  source file. Suppression covers editor events only — an explicit `syncTo` from Hg Changes is always honoured.
- Reloading the history keeps the previous rows on screen until the new ones arrive instead of blanking
  the table first, and out-of-order `hg log` results are dropped by a generation counter.
- Hg Changes click behaviour: **single click opens the diff** immediately, **double click opens the file**
  (the previous `Ctrl+double-click` shortcut for diff is gone).
- The diff now reuses a single editor tab instead of spawning a new one per file, keeps the focus in the
  file list, and the tab is titled with the file name only instead of the full path.
- The UTF-8 BOM returned by `hg cat` is stripped, so the first line of a diff is no longer reported as
  changed because of an invisible U+FEFF character.
- Added (`A`) and untracked (`?`) files diff against an empty base instead of failing with
  "Could not retrieve base version"; files missing locally (`R`) diff against an empty right side.
- Hg Changes table layout: the eye and `St` columns have a fixed width and no longer resize with the
  tool window — only `File Path` grows and shrinks.
- Hg Changes toolbar rows wrap onto several lines (`WrapLayout`) instead of being cut off when the tool
  window is docked vertically.

### Added (initial)
- Initial scaffold created from [IntelliJ Platform Plugin Template](https://github.com/JetBrains/intellij-platform-plugin-template)
- Ported Mercurial tooling from the HgVs Visual Studio extension:
  - **Hg Changes** tool window: modified/added/removed/untracked files with comparison modes
    (uncommitted, entire branch vs parent, vs parent branch HEAD, vs custom branch), filter/exclude,
    open, diff (Ctrl+double-click) and revert of selected files.
  - **TODO mode**: scans TODO comments in changed files, including unsaved editor buffers, with polling.
  - **Hg File History** tool window: `hg log -f` for a file, open a revision, diff modes
    (vs previous, vs current file, selected vs selected).
  - **Hg Export** actions: copy open editor files to a folder or open the folder in Total Commander.
