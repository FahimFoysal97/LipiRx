package com.snehonir.lipirx.domain.common

/** Pure functional use case interface. */
fun interface LipiRxUseCase<in Params, out Output> {
    operator fun invoke(params: Params): Output
}

/** Suspend use case interface returning a typed [Result]. */
fun interface LipiRxSuspendUseCase<in Params, out Output> {
    suspend operator fun invoke(params: Params): Result<Output>
}

/** Void parameter object for parameterless use cases. */
object LipiRxNoParams
