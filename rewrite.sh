#!/bin/bash
git filter-branch -f --env-filter '
export GIT_AUTHOR_NAME="Sheshan-zero"
export GIT_AUTHOR_EMAIL="sheshandealwis20021@gmail.com"
export GIT_COMMITTER_NAME="Sheshan-zero"
export GIT_COMMITTER_EMAIL="sheshandealwis20021@gmail.com"
' HEAD
