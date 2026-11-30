package ua.kpi.comsys.polyglot.kotlin

import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.ConversionRequest
import ua.kpi.comsys.polyglot.java.JavaRateRepository

class CurrencyRiskProcessor(private val repository: JavaRateRepository) : AutoCloseable {
    private val LoomDispatcher = Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + LoomDispatcher)

    suspend fun processBatchConversions(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal,
        clientTier: String = "STANDARD"
    ): List<BigDecimal> = coroutineScope {
        require(fallbackRate.signum() > 0) { "Fallback rate must be positive" }
        val feePolicy = repository.getFeePolicy(clientTier)
        val feeMultiplier = BigDecimal.ONE.add(feePolicy.feePercent())

        requests.map { req ->
            async(LoomDispatcher) {
                val rate = repository.findExchangeRate(req.sourceCurrency(), req.targetCurrency())
                    ?: fallbackRate
                val baseAmount = req.amount().multiply(rate)
                baseAmount.multiply(feeMultiplier)
            }
        }.awaitAll()
    }

    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun convertBatchAsync(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal = BigDecimal.ONE,
        clientTier: String = "STANDARD"
    ): CompletableFuture<List<BigDecimal>> {
        require(fallbackRate.signum() > 0) { "Fallback rate must be positive" }
        val snapshot = requests.toList()
        return scope.future {
            processBatchConversions(snapshot, fallbackRate, clientTier)
        }
    }

    // Java can use both the instance API above and this static overload.
    // The caller owns the processor and closes it when all work is complete.
    companion object {
        @JvmStatic
        @JvmOverloads
        @Throws(IllegalArgumentException::class)
        fun convertBatchAsync(
            processor: CurrencyRiskProcessor,
            requests: List<ConversionRequest>,
            fallbackRate: BigDecimal = BigDecimal.ONE,
            clientTier: String = "STANDARD"
        ): CompletableFuture<List<BigDecimal>> =
            processor.convertBatchAsync(requests, fallbackRate, clientTier)
    }

    override fun close() {
        scope.cancel()
        LoomDispatcher.close()
    }
}
