# GitHub Actions Self-Hosted Runner Setup (Ubuntu)

Use this once on your VM (`<server-ip>`) so deployments happen automatically on push.

## 1) Install prerequisites

```bash
sudo apt update
sudo apt install -y curl tar git openjdk-21-jdk nodejs npm
```

## 2) Create a dedicated runner user

```bash
sudo useradd -m -s /bin/bash github-runner 2>/dev/null || true
sudo mkdir -p /opt/actions-runner
sudo chown -R github-runner:github-runner /opt/actions-runner
```

## 3) Register runner with your GitHub repo

In GitHub: `Settings -> Actions -> Runners -> New self-hosted runner -> Linux x64`

Then run the shown commands as `github-runner` (replace URL/token with your values):

```bash
sudo -u github-runner -H bash -c '
cd /opt/actions-runner
curl -o actions-runner.tar.gz -L https://github.com/actions/runner/releases/latest/download/actions-runner-linux-x64.tar.gz
tar xzf actions-runner.tar.gz
./config.sh --url https://github.com/<owner>/<repo> --token <token> --labels occupi-prod
'
```

## 4) Install and start runner service

```bash
cd /opt/actions-runner
if [ -f ./svc.sh ]; then
  sudo ./svc.sh install github-runner
  sudo ./svc.sh start
else
  sudo tee /etc/systemd/system/github-actions-runner.service >/dev/null <<'EOF'
[Unit]
Description=GitHub Actions Runner (Occupi)
After=network.target

[Service]
User=github-runner
WorkingDirectory=/opt/actions-runner
ExecStart=/opt/actions-runner/bin/runsvc.sh
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
EOF
  sudo systemctl daemon-reload
  sudo systemctl enable --now github-actions-runner
fi

sudo systemctl status github-actions-runner --no-pager || true
```

## 5) Allow runner to deploy Occupi via sudo (no password)

Create sudoers rule:

```bash
sudo tee /etc/sudoers.d/github-runner-occupi >/dev/null <<'EOF'
github-runner ALL=(root) NOPASSWD: /bin/mkdir, /bin/cp, /bin/chown, /bin/chmod, /bin/systemctl
EOF
sudo chmod 440 /etc/sudoers.d/github-runner-occupi
```

## 6) Ensure app folder exists

```bash
sudo mkdir -p /opt/occupi/{data,logs}
sudo chown -R occupi:occupi /opt/occupi
```

## 7) Trigger deployment

Push to `main` (or `master`) or run workflow manually:

- Workflow: `Deploy To Server`
- Runner label expected by workflow: `occupi-prod`

## Notes

- `CI` workflow runs on GitHub-hosted runner for PRs and non-main branches.
- `Deploy To Server` runs only on your self-hosted runner and performs in-place deployment.
