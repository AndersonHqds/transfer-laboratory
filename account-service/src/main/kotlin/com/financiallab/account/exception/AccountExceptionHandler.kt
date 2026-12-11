package com.financiallab.account.exception

import com.financiallab.account.dto.ApiError
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import java.time.Clock
import java.time.Instant

@RestControllerAdvice
class AccountExceptionHandler(
    private val clock: Clock,
) {

    @ExceptionHandler(AccountNotFoundException::class)
    fun handleNotFound(exception: AccountNotFoundException): ResponseEntity<ApiError> =
        error(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", exception.message ?: "Account not found")

    @ExceptionHandler(DuplicateAccountException::class)
    fun handleDuplicate(exception: DuplicateAccountException): ResponseEntity<ApiError> =
        error(HttpStatus.CONFLICT, "ACCOUNT_ALREADY_EXISTS", exception.message ?: "Account already exists")

    @ExceptionHandler(InvalidAccountStateException::class)
    fun handleInvalidState(exception: InvalidAccountStateException): ResponseEntity<ApiError> =
        error(HttpStatus.CONFLICT, "INVALID_ACCOUNT_STATE", exception.message ?: "Invalid account state")

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(exception: MethodArgumentNotValidException): ResponseEntity<ApiError> {
        val message = exception.bindingResult.fieldErrors.firstOrNull()?.defaultMessage ?: "Invalid request"
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", message)
    }

    @ExceptionHandler(
        HttpMessageNotReadableException::class,
        MethodArgumentTypeMismatchException::class,
    )
    fun handleMalformedRequest(exception: Exception): ResponseEntity<ApiError> =
        error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Invalid request")

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(exception: Exception): ResponseEntity<ApiError> {
        logger.error("Unexpected error processing account request", exception)
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected internal error")
    }

    private fun error(status: HttpStatus, code: String, message: String): ResponseEntity<ApiError> =
        ResponseEntity.status(status).body(
            ApiError(
                code = code,
                message = message,
                timestamp = Instant.now(clock),
            ),
        )

    companion object {
        private val logger = LoggerFactory.getLogger(AccountExceptionHandler::class.java)
    }
}
