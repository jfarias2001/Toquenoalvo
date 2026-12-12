plugins {
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

application {
    mainClass = "com.puc.toque_no_alvo.servidor.ServidorPartidas"
}

dependencies {
    implementation(libs.json)
    runtimeOnly(libs.sqlite.jdbc)
}
