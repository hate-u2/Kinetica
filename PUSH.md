# Push Kinetica to GitHub

Repo: https://github.com/hate-u2/Kinetica

Each version has its own folder and branch:

| Folder | Branch | Minecraft | JDK |
|---|---|---|---|
| `Kinetica-1.21.11` | `main` | 1.21.11 | 21 |
| `Kinetica-26.3` | `26.3` | 26.3 | 25 |

Open one folder at a time in VS Code and use its terminal.

## Push 1.21.11 (in `Kinetica-1.21.11`)

```bash
git branch --show-current   # must say: main
```

If it doesn't say `main`, run `git switch main`, then check again.

```bash
git pull
git add .
git status
git commit -m "Updates to Kinetica vx.x.x"
git push
```

## Push 26.3 (in `Kinetica-26.3`)

```bash
git branch --show-current   # must say: 26.3
```

If it doesn't say `26.3`, run `git switch 26.3`, then check again.

```bash
git pull
git add .
git status
git commit -m "Updates to Kinetica vx.x.x+26.3"
git push
```

Change the message in quotes first. If `git switch` or `git pull` shows an error, stop and fix that before going on. An "already used" or "already checked out" error usually means you have the other version's folder open.

A push from one folder doesn't change the other version. To have a change in both, make it in both folders.

## First-time setup (only once)

Don't have the project yet:

```bash
git clone https://github.com/hate-u2/Kinetica.git Kinetica-1.21.11
cd Kinetica-1.21.11
git worktree add ../Kinetica-26.3 26.3
```

Already have the `Kinetica-1.21.11` folder and only need 26.3 (run inside it):

```bash
git fetch origin
git worktree add ../Kinetica-26.3 26.3
```