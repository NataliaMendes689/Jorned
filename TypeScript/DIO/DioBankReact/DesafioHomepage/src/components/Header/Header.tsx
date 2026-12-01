import { Center, Heading } from '@chakra-ui/react'
import './Header.css'

export const Header = () => {
  return (
    <Center as='header' className='header'>
      <Heading as='h1' size='lg' color='white'>
        Dio Bank
      </Heading>
    </Center>
  )
}
