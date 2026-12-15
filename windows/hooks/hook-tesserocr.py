"""tesserocr's Windows wheels store their native engine beside the package."""
from PyInstaller.utils.hooks import collect_delvewheel_libs_directory,copy_metadata

datas,binaries=collect_delvewheel_libs_directory('tesserocr')
datas+=copy_metadata('tesserocr')
hiddenimports=['tesserocr.tesserocr']
