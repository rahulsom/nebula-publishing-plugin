/*
 * Copyright 2015-2020 Netflix, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package nebula.plugin.publishing.maven

import nebula.test.PluginProjectSpec
import org.gradle.api.Project
import org.gradle.api.logging.Logger
import spock.lang.Unroll
import spock.util.environment.RestoreSystemProperties

class MavenScmPluginSpec extends PluginProjectSpec {
    String pluginName = 'com.netflix.nebula.maven-scm'

    @Unroll
    def 'test scm pattern #scmOrigin'() {
        when:
        def project = Mock(Project)
        project.logger >> Mock(Logger)
        def scmPlugin = new MavenScmPlugin()

        then:
        scmPlugin.calculateUrlFromOrigin(scmOrigin, project) == calculatedUrl

        where:
        scmOrigin                                                        | calculatedUrl
        'https://fake-scm.com/foo/bar.git'                               | 'https://fake-scm.com/foo/bar'
        'https://github.com/nebula-plugins/nebula-publishing-plugin'     | 'https://github.com/nebula-plugins/nebula-publishing-plugin'
        'https://github.com/nebula-plugins/nebula-publishing-plugin/'    | 'https://github.com/nebula-plugins/nebula-publishing-plugin'
        'https://github.com/nebula-plugins/nebula-publishing-plugin.git' | 'https://github.com/nebula-plugins/nebula-publishing-plugin'
        'git@github.com:nebula-plugins/nebula-publishing-plugin.git'     | 'https://github.com/nebula-plugins/nebula-publishing-plugin'
        'git@github.com:username/nebula-publishing-plugin.git'           | 'https://github.com/username/nebula-publishing-plugin'
        'git@github.com:username/nebula-publishing-plugin'               | 'https://github.com/username/nebula-publishing-plugin'
        'git@github.com:username/something-legit'                        | 'https://github.com/username/something-legit'
        'https://github.com/team/legit'                                 | 'https://github.com/team/legit'
        'git@github.com:team@work/library.git'                          | 'https://github.com/team@work/library'
        'git@github.com:team@work/library'                              | 'https://github.com/team@work/library'
        'https://example.org/team@work/library.git'                     | 'https://example.org/team@work/library'
        'https://example.org/team@work/library'                         | 'https://example.org/team@work/library'
        'ssh://git@example.org/team@work/library.git'                   | 'https://example.org/team@work/library'
        'git://example.org/team@work/library'                           | 'https://example.org/team@work/library'
        'http://example.org/team@work/library/'                         | 'https://example.org/team@work/library'
        'git@example.org:/srv/git/library.git'                         | 'https://example.org//srv/git/library'
        'git@example.org:/srv/git/library'                             | 'https://example.org//srv/git/library'
        'git+ssh://git@example.org/team/library.git'                   | 'https://example.org/team/library'
        'git+ssh://git@example.org/team/library'                       | 'https://example.org/team/library'
        'ssh+git://git@example.org/team/library.git'                   | 'https://example.org/team/library'
        'ssh+git://git@example.org/team/library'                       | 'https://example.org/team/library'
    }

    @Unroll
    def 'retains local origin #scmOrigin with a warning'() {
        given:
        def project = Mock(Project)
        def logger = Mock(Logger)
        project.logger >> logger

        when:
        def calculatedUrl = MavenScmPlugin.calculateUrlFromOrigin(scmOrigin, project)

        then:
        calculatedUrl == scmOrigin
        1 * logger.warn("Unable to convert $scmOrigin to https form in MavenScmPlugin. Using original value.")

        where:
        scmOrigin << [
            '/srv/git/library',
            '/srv/git/library.git',
            'file:///srv/git/library',
            'file:///srv/git/library.git',
            'file://localhost/srv/git/library',
            'file://localhost/srv/git/library.git',
            'file:/srv/git/library',
            '../repos/library',
            './repos/library',
            'repos/library'
        ]
    }

    @Unroll
    @RestoreSystemProperties
    def 'retains Windows drive origin #scmOrigin with a warning'() {
        given:
        def project = Mock(Project)
        def logger = Mock(Logger)
        project.logger >> logger
        System.setProperty('os.name', 'Windows 11')

        when:
        def calculatedUrl = MavenScmPlugin.calculateUrlFromOrigin(scmOrigin, project)

        then:
        calculatedUrl == scmOrigin
        1 * logger.warn("Unable to convert $scmOrigin to https form in MavenScmPlugin. Using original value.")

        where:
        scmOrigin << [
            'C:/repos/library',
            'C:\\repos\\library',
            'C:/repos/library.git',
            'C:\\repos\\library.git',
            'c:/repos/library',
            'c:\\repos\\library',
            'C:repos/library',
            'C:repos\\library',
            'c:library'
        ]
    }

    @Unroll
    @RestoreSystemProperties
    def 'converts single-letter SCP hosts on #osName'() {
        given:
        def project = Mock(Project)
        def logger = Mock(Logger)
        project.logger >> logger
        System.setProperty('os.name', osName)

        when:
        def calculatedUrl = MavenScmPlugin.calculateUrlFromOrigin('c:/srv/git/library', project)

        then:
        calculatedUrl == 'https://c//srv/git/library'
        0 * logger.warn(_)

        where:
        osName << ['Linux', 'Mac OS X']
    }
}
