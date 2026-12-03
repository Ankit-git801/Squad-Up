package app.squadup

import app.squadup.config.AppProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(AppProperties::class)
class SquadUpApplication

fun main(args: Array<String>) {
    runApplication<SquadUpApplication>(*args)
}
