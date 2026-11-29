package nl.rhaydus.softcover.core.component.person

sealed interface PersonRowEvent<K> {
    data class Clicked<K>(val key: K) : PersonRowEvent<K>
}
