package app.picgather.upload

import app.picgather.photos.PhotoAccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** AC-9: 권한 결과에 따른 목록 표시와, 위치 권한이 없을 때 몰래 올리지 않기. */
@RunWith(RobolectricTestRunner::class)
class UploadViewModelPhotoAccessTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val library = FakePhotoLibrary(listOf(photo(2), photo(1)))
    private val reader = FakeReader()
    private val upload = FakeUpload()
    private fun viewModel() = UploadViewModel(FakeDriveAuth(), library, reader::read, upload, main.dispatcher)

    @Test
    fun partialAccessShowsOnlyAllowedPhotosWithNotice() {
        val vm = viewModel()

        vm.onPhotoAccess(PhotoAccess.Granted(partial = true, location = true))

        assertEquals(PhotoAccess.Granted(partial = true, location = true), vm.state.value.photoAccess)
        assertEquals(library.photos, vm.state.value.photos)
    }

    @Test
    fun deniedAccessShowsNoPhotos() {
        val vm = viewModel()

        vm.onPhotoAccess(PhotoAccess.Denied(canAskAgain = false))

        assertEquals(PhotoAccess.Denied(canAskAgain = false), vm.state.value.photoAccess)
        assertTrue(vm.state.value.photos.isEmpty())
    }

    @Test
    fun missingLocationPermissionBlocksUploadWithCause() {
        val vm = viewModel()
        vm.onPhotoAccess(PhotoAccess.Granted(partial = false, location = false))

        vm.upload(library.photos.first())

        assertEquals(UploadState.Failed(UploadError.LocationPermissionMissing), vm.state.value.upload)
        assertTrue(reader.reads.isEmpty())
        assertTrue(library.opened.isEmpty())
        assertTrue(upload.uploaded.isEmpty())
    }
}
