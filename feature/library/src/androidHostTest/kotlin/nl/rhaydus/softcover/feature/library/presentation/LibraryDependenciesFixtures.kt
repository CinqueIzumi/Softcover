package nl.rhaydus.softcover.feature.library.presentation

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveBooksByIdsUseCase
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies

internal fun LibraryDependencies.stubBooksByIds(books: () -> List<Book>) {
    val useCase = mockk<ObserveBooksByIdsUseCase>()

    every {
        useCase(any())
    } answers {
        val ids = firstArg<List<Int>>()

        flowOf(books().filter { book -> book.id in ids })
    }

    every {
        observeBooksByIdsUseCase
    } returns useCase
}
