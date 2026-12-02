import { Box, Container, Flex } from '@chakra-ui/react'
import type { ReactNode } from 'react'
import { Footer } from './Footer'
import { Header } from './Header'

export const Layout = ({ children }: { children: ReactNode }) => (
  <Flex direction="column" minHeight="100vh" bg="bg.subtle">
    <Header />
    <Box as="main" flex="1" paddingY={{ base: '6', md: '12' }}>
      <Container maxWidth="md">{children}</Container>
    </Box>
    <Footer />
  </Flex>
)
