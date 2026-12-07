# Copyright (C) 2009 The Android Open Source Project
# Copyright (C) 2019 The Mokee Open Source Project
# Copyright (C) 2019 The LineageOS Open Source Project
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

import common
import re

def AddImage(info, dir, basename, dest):
  name = basename
  data = info.input_zip.read(dir + "/" + basename)
  common.ZipWriteStr(info.output_zip, name, data)
  info.script.AppendExtra('package_extract_file("%s", "%s");' % (name, dest))

def FullOTA_InstallBegin(info):
  AddImage(info, "RADIO", "super_dummy.img", "/tmp/super_dummy.img");
  info.script.AppendExtra('package_extract_file("install/bin/flash_super_dummy.sh", "/tmp/flash_super_dummy.sh");')
  info.script.AppendExtra('set_metadata("/tmp/flash_super_dummy.sh", "uid", 0, "gid", 0, "mode", 0755);')
  info.script.AppendExtra('run_program("/tmp/flash_super_dummy.sh");')
  return

def FullOTA_InstallEnd(info):
  MoveVariantFirmware(info)

def IncrementalOTA_InstallEnd(info):
  MoveVariantFirmware(info)

def MoveVariantFirmware(info):
  # A device whose firmware differs per hardware variant keeps the variants
  # under /vendor/firmware/variant/<name>/ and ships move_files.sh in
  # install/bin to promote the matching one at install time. A device that
  # has no such split simply does not provide the script, and this does
  # nothing: checking the target files here keeps the mount out of the
  # updater-script of every tree that inherits this common one.
  names = info.input_zip.namelist()
  if ("INSTALL/bin/move_files.sh" not in names and
      "install/bin/move_files.sh" not in names):
    return
  info.script.Mount("/vendor")
  info.script.AppendExtra('ui_print("Installing variant firmware...");')
  info.script.AppendExtra('run_program("/sbin/sh", "/tmp/install/bin/move_files.sh");')
  info.script.Unmount("/vendor")
