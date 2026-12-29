# Preparing a public repository

Public source and runtime preferences are separate. Do not upload the entire working folder as an unfiltered ZIP.

1. Keep real developer values in ignored `.env`; commit only `.env.example` with blank placeholders. Keep app choices and location in the TV's launcher settings.
2. Keep signing keys, ADB keys, device rollback state, screenshots, preferences and upgrade backups in ignored `.private/` or `qa/`. Local toolchains, build outputs, key containers and local environment variants are ignored too.
3. Review the actual files staged for commit, including filenames, before publishing. Ignore rules do not remove previously tracked files. If a repository already had secrets committed, removing current files does not remove history; revoke/rotate exposed credentials and review history separately.
4. Public compatibility reports should include shared hardware/firmware information only. Use `tools/device_info.py`, which excludes unique device IDs, network identifiers and accounts. Optional destination package versions are explicitly selected with `--package`.
5. Run the build/unit/lint checks from README and the Python tool tests. Read the documented tested/untested boundaries. Do not describe physical remote or firmware behavior as universally supported.

No API key or user credential is required by the launcher. Selected city searches and enabled weather/prayer requests go directly from the TV to their documented providers; YouTube is opened as a separate installed app. External camera-app credentials and LAN connections are outside this repository's runtime configuration.

Before pushing, check the author and committer identities with `git var GIT_AUTHOR_IDENT` and `git var GIT_COMMITTER_IDENT`. Review the commits you plan to publish. The build and deployment tools never push to GitHub.
