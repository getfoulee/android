# Image for the factory agents: JDK, Android SDK, Node (plugin hooks), Claude Code, gh and the
# pinned plugins (factory/plugins.lock).
# linux/amd64 only: Google publishes the Linux build tools for x86-64 (see docker-compose.yml).
# Debian trixie: the JDK 21 comes from its own repository, Node from the official image.
FROM node:26-trixie-slim

# gh 2.105.0 and its checksum: the pin of Vigie, verified there on 2026-11-26.
ARG GH_VERSION=2.105.0
ARG GH_DEB_SHA256=1dac939af3e84fb3861927c984b357531341be9403b889e4aa86e8822145a09d
RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      ca-certificates curl git jq unzip procps openjdk-21-jdk-headless \
 && curl -fsSLo /tmp/gh.deb \
      "https://github.com/cli/cli/releases/download/v${GH_VERSION}/gh_${GH_VERSION}_linux_amd64.deb" \
 && echo "${GH_DEB_SHA256}  /tmp/gh.deb" | sha256sum -c - \
 && apt-get install -y --no-install-recommends /tmp/gh.deb \
 && rm -rf /tmp/gh.deb /var/lib/apt/lists/* \
 && gh --version | grep -q "gh version ${GH_VERSION} "

# Non-root user: the agents refuse the no-permissions mode as root. The mount points of the named
# volumes exist in the image, owned by `factory`: Docker copies these rights on first mount.
RUN userdel -r node \
 && useradd -m -u 1000 factory \
 && mkdir -p /opt/android-sdk/cmdline-tools /workspace /home/factory/.gradle \
 && chown -R factory:factory /opt/android-sdk /workspace /home/factory/.gradle
USER factory
ENV JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
    ANDROID_HOME=/opt/android-sdk \
    PATH="/home/factory/.local/bin:/opt/android-sdk/cmdline-tools/latest/bin:/opt/android-sdk/platform-tools:${PATH}" \
    FACTORY_AGENT=1

# Android command-line tools 24.0 (build 17093898, released on 2026-12-04). The download page gives no
# checksum: this one was read in a public pull request that installed the same archive, on 2026-12-28.
# A different archive stops the build: check its origin before changing the value.
# Building this image accepts the Android SDK licences in the board's name.
ARG CMDLINE_TOOLS_BUILD=17093898
ARG CMDLINE_TOOLS_SHA256=c71a5ad028f8cd0ed744b0876beb0007f93d082a7ba3e215685bb2b6420da9d3
ARG BUILD_TOOLS_VERSION=36.0.0
RUN curl -fsSLo /tmp/tools.zip \
      "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_BUILD}_latest.zip" \
 && echo "${CMDLINE_TOOLS_SHA256}  /tmp/tools.zip" | sha256sum -c - \
 && unzip -q /tmp/tools.zip -d /opt/android-sdk/cmdline-tools \
 && mv /opt/android-sdk/cmdline-tools/cmdline-tools /opt/android-sdk/cmdline-tools/latest \
 && rm /tmp/tools.zip \
 && (yes || true) | sdkmanager --licenses >/dev/null \
 && sdkmanager "platform-tools" "build-tools;${BUILD_TOOLS_VERSION}" >/dev/null \
 && "$ANDROID_HOME/build-tools/${BUILD_TOOLS_VERSION}/aapt2" version
# The platform (android.jar) is not pinned here: the Android Gradle Plugin installs the one that
# compileSdk asks for, since the licences are accepted.

# Claude Code: the pin of Vigie, verified there on 2026-11-26.
ARG CLAUDE_CODE_VERSION=2.1.326
RUN curl -fsSL https://claude.ai/install.sh | bash -s "${CLAUDE_CODE_VERSION}" \
 && claude --version | grep -q "^${CLAUDE_CODE_VERSION} "

# Plugins and skills, at the exact SHA of factory/plugins.lock
COPY --chown=factory:factory factory/plugins.lock factory/bin/install-plugins.sh /tmp/plugins/
RUN bash /tmp/plugins/install-plugins.sh /tmp/plugins/plugins.lock

WORKDIR /workspace
COPY --chown=factory:factory docker/entrypoint.sh /usr/local/bin/factory-entrypoint
ENTRYPOINT ["factory-entrypoint"]
