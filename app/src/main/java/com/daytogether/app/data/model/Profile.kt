package com.daytogether.app.data.model

data class Profile(val id: Long, val name: String, val color: Int) {
    companion object {
        const val MAX_NAME_LENGTH = 30
    }
}
