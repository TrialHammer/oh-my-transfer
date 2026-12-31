# Build OhMyTransfer

Use Maven and the JDK specified in [pom.xml](../pom.xml). Run `mvn clean package` at the repository root or `mvn test` for tests alone. Install the OhMyTransfer JAR from `target/`.

The plugin compiles against Paper’s login Cookie API. Use the runtime your server requires. Follow the [two-server setup](setup.md) to test client compatibility and both endpoints after building.
